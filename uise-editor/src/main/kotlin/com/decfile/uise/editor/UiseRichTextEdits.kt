/*
 * Copyright 2026 Evgeny Sidorov (decfile.com)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.decfile.uise.editor

import androidx.compose.ui.text.TextRange

/** A changed text and the selection after it. */
internal data class UiseEdit(val rich: UiseRichText, val selection: TextRange)

private val EmphasisStyles =
    setOf(UiseRichStyle.Bold, UiseRichStyle.Italic, UiseRichStyle.Underline, UiseRichStyle.Strikethrough)

/** Qt's `QChar::isSpace`, which counts the non-breaking space too. */
internal fun isSpaceChar(c: Char): Boolean = c.isWhitespace() || c == '\u00A0'

// --- Spans ---

/** The styles of the character at [offset]. */
private fun UiseRichText.stylesAt(offset: Int): List<UiseRichSpan> = spans.filter { offset >= it.start && offset < it.end }

/**
 * The styles that text typed at [position] takes when nothing else was chosen: those of the character before it.
 * A link is taken only from inside it, and a mention never.
 */
internal fun caretStyles(rich: UiseRichText, position: Int): Set<UiseRichStyle> =
    rich.spans
        .filter { span ->
            when (span.style) {
                is UiseRichStyle.Mention -> false
                is UiseRichStyle.Link -> span.start < position && span.end > position
                else -> span.start < position && span.end >= position
            }
        }
        .mapTo(LinkedHashSet()) { it.style }

/** The styles of text that replaces [start] to [end]: those of its first character. */
private fun replacedStyles(rich: UiseRichText, start: Int, end: Int): Set<UiseRichStyle> =
    rich.stylesAt(start)
        .filter { span ->
            when (span.style) {
                is UiseRichStyle.Mention -> false
                is UiseRichStyle.Link -> span.start <= start && span.end >= end
                else -> true
            }
        }
        .mapTo(LinkedHashSet()) { it.style }

/** The format of a line that a new line makes after a line of [format]. */
private fun continuation(format: UiseLineFormat): UiseLineFormat {
    val kind =
        when (val kind = format.kind) {
            is UiseLineKind.Bullet -> kind.copy(checked = kind.checked?.let { false })
            is UiseLineKind.Numbered -> kind.copy(start = 1)
            is UiseLineKind.Heading, UiseLineKind.Divider -> UiseLineKind.Paragraph
            UiseLineKind.Paragraph, UiseLineKind.Raw -> kind
        }
    return format.copy(kind = kind, continues = false)
}

/**
 * Replaces [start] to [end] with [replacement], which gets [styles]. Spans and line formats move with the text.
 */
internal fun replaceText(
    rich: UiseRichText,
    start: Int,
    end: Int,
    replacement: String,
    styles: Set<UiseRichStyle>,
): UiseRichText {
    val text = rich.text.replaceRange(start, end, replacement)
    val delta = replacement.length - (end - start)
    val spans = ArrayList<UiseRichSpan>(rich.spans.size + styles.size)
    for (span in rich.spans) {
        if (span.start < start) spans.add(span.copy(end = minOf(span.end, start)))
        if (span.end > end) spans.add(span.copy(start = maxOf(span.start, end) + delta, end = span.end + delta))
    }
    if (replacement.isNotEmpty()) {
        styles.forEach { spans.add(UiseRichSpan(it, start, start + replacement.length)) }
    }
    return UiseRichText(text, spans, replacedLines(rich, start, end, replacement))
}

private fun replacedLines(
    rich: UiseRichText,
    start: Int,
    end: Int,
    replacement: String,
): List<UiseLineFormat> {
    val first = rich.lineIndex(start)
    val last = rich.lineIndex(end)
    val firstStart = rich.lineStart(first)
    // A deletion that takes the whole beginning of a line keeps the format of the line whose text stays.
    val surviving = if (start == firstStart && last > first) rich.lines[last] else rich.lines[first]
    val added = replacement.count { it == '\n' }
    val replaced = ArrayList<UiseLineFormat>(added + 1)
    if (added == 0) {
        replaced.add(surviving)
    } else if (surviving.kind is UiseLineKind.Heading) {
        // Enter at the end of a heading writes ordinary text, at its start an ordinary line above it.
        val before = start > firstStart || replacement.substringBefore('\n').isNotEmpty()
        val after = replacement.substringAfterLast('\n').isNotEmpty() || end < rich.lineEnd(last)
        val plain = continuation(surviving)
        when {
            !before -> {
                repeat(added) { replaced.add(plain) }
                replaced.add(surviving)
            }
            !after -> {
                replaced.add(surviving)
                repeat(added) { replaced.add(plain) }
            }
            else -> repeat(added + 1) { replaced.add(surviving) }
        }
    } else {
        replaced.add(surviving)
        repeat(added) { replaced.add(continuation(surviving)) }
    }
    return rich.lines.subList(0, first) + replaced + rich.lines.subList(last + 1, rich.lines.size)
}

// --- Typing ---

/** A line whose format Backspace at its start takes off. A continued list item joins the line above instead. */
private fun UiseLineFormat.isStructured(): Boolean =
    !continues &&
        (quote > 0 || kind is UiseLineKind.Bullet || kind is UiseLineKind.Numbered || kind is UiseLineKind.Heading)

/** One step out of a list or a quote, or out of a heading. */
private fun stepOut(format: UiseLineFormat): UiseLineFormat =
    when (val kind = format.kind) {
        is UiseLineKind.Bullet ->
            if (kind.level > 0) {
                format.copy(kind = kind.copy(level = kind.level - 1))
            } else {
                format.copy(kind = UiseLineKind.Paragraph)
            }
        is UiseLineKind.Numbered ->
            if (kind.level > 0) {
                format.copy(kind = kind.copy(level = kind.level - 1))
            } else {
                format.copy(kind = UiseLineKind.Paragraph)
            }
        is UiseLineKind.Heading -> format.copy(kind = UiseLineKind.Paragraph)
        else -> format.copy(quote = (format.quote - 1).coerceAtLeast(0))
    }

private fun UiseRichText.withLine(index: Int, format: UiseLineFormat): UiseRichText =
    copy(lines = lines.toMutableList().also { it[index] = format })

private fun mentions(rich: UiseRichText): List<UiseRichSpan> = rich.spans.filter { it.style is UiseRichStyle.Mention }

/** [start] to [end] widened so that no mention is cut. */
internal fun widenToMentions(rich: UiseRichText, start: Int, end: Int): TextRange {
    var from = start
    var to = end
    for (mention in mentions(rich)) {
        if (mention.start < to && mention.end > from) {
            from = minOf(from, mention.start)
            to = maxOf(to, mention.end)
        }
    }
    return TextRange(from, to)
}

/** [position], moved to the end of a mention that it is strictly inside of. */
private fun outOfMention(rich: UiseRichText, position: Int): Int =
    mentions(rich).firstOrNull { position > it.start && position < it.end }?.end ?: position

/** Cuts from [replacement] and the replaced text what did not change, so that unchanged characters keep their styles. */
private fun changedPart(
    text: String,
    start: Int,
    end: Int,
    replacement: String,
): Triple<Int, Int, String> {
    var prefix = 0
    while (prefix < end - start && prefix < replacement.length && text[start + prefix] == replacement[prefix]) prefix++
    if (prefix > 0 && replacement[prefix - 1].isHighSurrogate()) prefix--
    var suffix = 0
    while (
        suffix < end - start - prefix &&
        suffix < replacement.length - prefix &&
        text[end - 1 - suffix] == replacement[replacement.length - 1 - suffix]
    ) {
        suffix++
    }
    if (suffix > 0 && replacement[replacement.length - suffix].isLowSurrogate()) suffix--
    return Triple(start + prefix, end - suffix, replacement.substring(prefix, replacement.length - suffix))
}

/**
 * What the keyboard did: replaced [start] to [end] with [replacement] while the selection was [selectionBefore].
 * [pending] is the formatting chosen at the caret, or null for none.
 *
 * Differs from a plain replacement where the editor's rules say so: a mention is never cut, Enter on an empty list
 * item or quote line leaves it, and Backspace at the start of a formatted line takes its format off first.
 */
internal fun userEdit(
    rich: UiseRichText,
    selectionBefore: TextRange,
    start: Int,
    end: Int,
    replacement: String,
    pending: Set<UiseRichStyle>?,
): UiseEdit {
    // Typing over a selection replaces all of it, even where the new text ends like the old one. An input method
    // rewriting the word it composes has no selection, and only its changed characters count.
    val overSelection = !selectionBefore.collapsed && selectionBefore.min == start && selectionBefore.max == end
    var (from, to, inserted) =
        if (overSelection) Triple(start, end, replacement) else changedPart(rich.text, start, end, replacement)
    if (from == to && inserted.isEmpty()) return UiseEdit(rich, TextRange(start + replacement.length))

    val caretAtLineStart = selectionBefore.collapsed && selectionBefore.start == to
    if (to - from == 1 && inserted.isEmpty() && rich.text[from] == '\n' && caretAtLineStart) {
        val line = rich.lineIndex(to)
        val format = rich.lines[line]
        if (format.isStructured()) return UiseEdit(rich.withLine(line, stepOut(format)), selectionBefore)
    }

    if (inserted == "\n" && from == to) {
        val line = rich.lineIndex(from)
        val format = rich.lines[line]
        val empty = rich.lineStart(line) == rich.lineEnd(line)
        val inListOrQuote = format.quote > 0 || format.kind is UiseLineKind.Bullet || format.kind is UiseLineKind.Numbered
        if (empty && inListOrQuote && !format.continues) return UiseEdit(rich.withLine(line, stepOut(format)), TextRange(from))
    }

    if (to > from) {
        val widened = widenToMentions(rich, from, to)
        from = widened.start
        to = widened.end
    } else {
        from = outOfMention(rich, from)
        to = from
    }

    val styles =
        when {
            pending != null -> {
                val link = caretStyles(rich, from).filterIsInstance<UiseRichStyle.Link>()
                pending.filterNot { it is UiseRichStyle.Mention || it is UiseRichStyle.Link }.toSet() + link
            }
            to > from -> replacedStyles(rich, from, to)
            else -> caretStyles(rich, from)
        }
    return UiseEdit(replaceText(rich, from, to, inserted, styles), TextRange(from + inserted.length))
}

// --- Inline styles ---

private fun covered(rich: UiseRichText, start: Int, end: Int, style: UiseRichStyle): BooleanArray {
    val flags = BooleanArray(end - start)
    for (span in rich.spans) {
        if (span.style != style) continue
        for (i in maxOf(start, span.start) until minOf(end, span.end)) flags[i - start] = true
    }
    return flags
}

/**
 * Whether every character from [start] to [end] that can have [style] has it. New lines do not count, and neither
 * does code for the emphasis styles.
 */
internal fun hasStyle(
    rich: UiseRichText,
    start: Int,
    end: Int,
    style: UiseRichStyle,
): Boolean {
    val has = covered(rich, start, end, style)
    val code = covered(rich, start, end, UiseRichStyle.Code)
    var any = false
    for (i in has.indices) {
        if (rich.text[start + i] == '\n' || (style in EmphasisStyles && code[i])) continue
        if (!has[i]) return false
        any = true
    }
    return any
}

private fun minus(spans: List<UiseRichSpan>, start: Int, end: Int, matches: (UiseRichStyle) -> Boolean): List<UiseRichSpan> =
    spans.flatMap { span ->
        if (!matches(span.style) || span.end <= start || span.start >= end) {
            listOf(span)
        } else {
            listOf(span.copy(end = start), span.copy(start = end)).filter { it.start < it.end }
        }
    }

/** The parts of [start] to [end] that no span matching [matches] covers. */
private fun gaps(rich: UiseRichText, start: Int, end: Int, matches: (UiseRichStyle) -> Boolean): List<TextRange> {
    val result = ArrayList<TextRange>()
    var at = start
    for (span in rich.spans.filter { matches(it.style) && it.start < end && it.end > start }.sortedBy { it.start }) {
        if (span.start > at) result.add(TextRange(at, span.start))
        at = maxOf(at, span.end)
    }
    if (at < end) result.add(TextRange(at, end))
    return result
}

/** Puts [style] on [start] to [end], or takes it off when it is there everywhere. */
internal fun toggleStyle(
    rich: UiseRichText,
    start: Int,
    end: Int,
    style: UiseRichStyle,
): UiseRichText {
    if (start >= end) return rich
    if (hasStyle(rich, start, end, style)) return rich.copy(spans = minus(rich.spans, start, end) { it == style })
    val spans =
        if (style == UiseRichStyle.Code) {
            val cleared = minus(rich.spans, start, end) { it in EmphasisStyles }
            cleared + gaps(rich, start, end) { it is UiseRichStyle.Mention }.map { UiseRichSpan(style, it.start, it.end) }
        } else if (style in EmphasisStyles) {
            rich.spans + gaps(rich, start, end) { it == UiseRichStyle.Code }.map { UiseRichSpan(style, it.start, it.end) }
        } else {
            rich.spans + UiseRichSpan(style, start, end)
        }
    return rich.copy(spans = spans)
}

/** The formatting chosen at the caret after [style] is toggled in [current]. */
internal fun togglePending(current: Set<UiseRichStyle>, style: UiseRichStyle): Set<UiseRichStyle> =
    when {
        style in current -> current - style
        style == UiseRichStyle.Code -> current - EmphasisStyles + style
        style in EmphasisStyles -> current - UiseRichStyle.Code + style
        else -> current + style
    }

// --- Lines ---

/** The lines a selection touches. A selection that ends at the start of a line does not touch that line. */
internal fun selectedLines(rich: UiseRichText, selection: TextRange): IntRange {
    val first = rich.lineIndex(selection.min)
    var last = rich.lineIndex(selection.max)
    if (!selection.collapsed && last > first && selection.max == rich.lineStart(last)) last--
    return first..last
}

private fun mapLines(rich: UiseRichText, lines: IntRange, change: (UiseLineFormat) -> UiseLineFormat): UiseRichText =
    rich.copy(lines = rich.lines.mapIndexed { i, format -> if (i in lines) change(format) else format })

private fun UiseLineFormat.takesKind(): Boolean = kind != UiseLineKind.Raw && kind != UiseLineKind.Divider

/** Makes the selected lines headings of [level], or ordinary lines for 0. */
internal fun setHeading(rich: UiseRichText, selection: TextRange, level: Int): UiseRichText {
    val kind = if (level <= 0) UiseLineKind.Paragraph else UiseLineKind.Heading(level.coerceAtMost(6))
    return mapLines(rich, selectedLines(rich, selection)) { if (it.takesKind()) it.copy(kind = kind) else it }
}

/** Makes the selected lines list items, or takes them out of the list when all of them are such items already. */
internal fun toggleList(rich: UiseRichText, selection: TextRange, numbered: Boolean): UiseRichText {
    val lines = selectedLines(rich, selection)
    fun isTarget(format: UiseLineFormat) =
        if (numbered) format.kind is UiseLineKind.Numbered else format.kind is UiseLineKind.Bullet
    val remove = lines.map { rich.lines[it] }.filter { it.takesKind() }.all(::isTarget)
    return mapLines(rich, lines) { format ->
        when {
            !format.takesKind() -> format
            remove -> format.copy(kind = UiseLineKind.Paragraph)
            isTarget(format) -> format
            else -> {
                val level = listLevel(format.kind) ?: 0
                format.copy(
                    kind = if (numbered) UiseLineKind.Numbered(level) else UiseLineKind.Bullet(level),
                    continues = false,
                )
            }
        }
    }
}

/** Quotes the selected lines one level, or takes all quoting off them when the first one is quoted. */
internal fun toggleQuote(rich: UiseRichText, selection: TextRange): UiseRichText {
    val lines = selectedLines(rich, selection)
    val level = if (rich.lines[lines.first].quote > 0) 0 else 1
    return mapLines(rich, lines) { it.copy(quote = level) }
}

/**
 * Moves the selected lines one level deeper or shallower ([delta] is 1 or -1): a list item in its list, a quoted
 * line in its quote. A list item on the first level leaves the list when moved shallower.
 */
internal fun indent(rich: UiseRichText, selection: TextRange, delta: Int): UiseRichText =
    mapLines(rich, selectedLines(rich, selection)) { format ->
        val level = listLevel(format.kind)
        when {
            level != null && level + delta < 0 -> format.copy(kind = UiseLineKind.Paragraph)
            level != null -> {
                val next = (level + delta).coerceAtMost(MAX_LIST_LEVEL)
                val kind =
                    when (val kind = format.kind) {
                        is UiseLineKind.Bullet -> kind.copy(level = next)
                        is UiseLineKind.Numbered -> kind.copy(level = next)
                        else -> kind
                    }
                format.copy(kind = kind)
            }
            format.quote > 0 -> format.copy(quote = (format.quote + delta).coerceIn(0, MAX_QUOTE_LEVEL))
            else -> format
        }
    }

/** Takes all formatting off the selected lines. Mentions stay. */
internal fun clearFormatting(rich: UiseRichText, selection: TextRange): UiseRichText {
    val lines = selectedLines(rich, selection)
    val start = rich.lineStart(lines.first)
    val end = rich.lineEnd(lines.last)
    val cleared = mapLines(rich, lines) { UiseLineFormat() }
    return cleared.copy(spans = minus(cleared.spans, start, end) { it !is UiseRichStyle.Mention })
}

/**
 * The number that a numbered item shows, for every line, and -1 for every other line. A list continues across the
 * items nested in it; any other line starts it again.
 */
internal fun listNumbers(lines: List<UiseLineFormat>): IntArray {
    val result = IntArray(lines.size) { -1 }
    val counters = HashMap<Int, Int>()
    var quote = 0
    lines.forEachIndexed { index, format ->
        if (format.quote != quote) counters.clear()
        quote = format.quote
        if (format.continues) return@forEachIndexed
        when (val kind = format.kind) {
            is UiseLineKind.Numbered -> {
                counters.keys.removeAll { it > kind.level }
                val number = counters[kind.level]?.plus(1) ?: kind.start
                counters[kind.level] = number
                result[index] = number
            }
            is UiseLineKind.Bullet -> counters.keys.removeAll { it >= kind.level }
            else -> counters.clear()
        }
    }
    return result
}

// --- Blocks ---

/**
 * A block of code in literal fences, as the desktop writes it, with [placeholder] selected. It goes on the caret's
 * line when that line is empty and below it otherwise.
 */
internal fun insertCodeBlock(rich: UiseRichText, selection: TextRange, placeholder: String): UiseEdit {
    val line = rich.lineIndex(selection.end)
    val empty = rich.lineStart(line) == rich.lineEnd(line)
    val at = rich.lineEnd(line)
    val block = "```\n$placeholder\n```"
    val inserted = if (empty) block else "\n$block"
    var result = replaceText(rich, at, at, inserted, emptySet())
    val first = if (empty) line else line + 1
    result = mapLines(result, first..first + 2) { UiseLineFormat() }
    val start = result.lineStart(first + 1)
    return UiseEdit(result, TextRange(start, start + placeholder.length))
}

/** A horizontal rule at the caret, with an ordinary line after it, where the caret goes. */
internal fun insertDivider(rich: UiseRichText, selection: TextRange): UiseEdit {
    val range = widenToMentions(rich, selection.min, selection.max)
    var result = replaceText(rich, range.start, range.end, "", emptySet())
    val caret = range.start
    val line = result.lineIndex(caret)
    val empty = result.lineStart(line) == result.lineEnd(line)
    result = replaceText(result, caret, caret, if (empty) "\n" else "\n\n", emptySet())
    val rule = if (empty) line else line + 1
    result = result.withLine(rule, UiseLineFormat(UiseLineKind.Divider))
    result = result.withLine(rule + 1, UiseLineFormat())
    return UiseEdit(result, TextRange(result.lineStart(rule + 1)))
}

// --- Links ---

/** What a link dialog starts with: the [title] and address [url] (null for a new link) of [start] to [end]. */
data class UiseLinkRequest(val title: String, val url: String?, val start: Int, val end: Int)

private fun linkAround(rich: UiseRichText, selection: TextRange): UiseRichSpan? =
    rich.spans.firstOrNull { span ->
        span.style is UiseRichStyle.Link &&
            if (selection.collapsed) {
                span.start < selection.start && span.end >= selection.start
            } else {
                span.start <= selection.min && span.end >= selection.max
            }
    }

private fun touchesMention(rich: UiseRichText, start: Int, end: Int): Boolean =
    mentions(rich).any { if (start == end) start > it.start && start < it.end else it.start < end && it.end > start }

/** The link to edit at [selection], the whole of it, or a new one. Null where no link can be: in code or a mention. */
internal fun linkRequest(rich: UiseRichText, selection: TextRange): UiseLinkRequest? {
    if (uiseInCodeBlock(rich, selection.min) || touchesMention(rich, selection.min, selection.max)) return null
    val link = linkAround(rich, selection)
    val start = link?.start ?: selection.min
    val end = link?.end ?: selection.max
    val title = rich.text.substring(start, end).replace('\n', ' ')
    return UiseLinkRequest(title, (link?.style as? UiseRichStyle.Link)?.url, start, end)
}

private val SchemeRegex = Regex("^(?:tel:|mailto:|[A-Za-z][A-Za-z0-9+.\\-]*:(?!\\d))", RegexOption.IGNORE_CASE)
private val EmailRegex = Regex("^[^\\s/@:]+@[^\\s/@:]+\\.[^\\s/@:]+$")

/**
 * The address stored for [url] as a user typed it. One with a scheme stays; `//host` gets `https:`, an e-mail
 * address `mailto:`, and anything else `https://`.
 */
internal fun normalizeLinkHref(url: String): String {
    val href = url.trim()
    return when {
        href.isEmpty() || SchemeRegex.containsMatchIn(href) -> href
        href.startsWith("//") -> "https:$href"
        EmailRegex.matches(href) -> "mailto:$href"
        else -> "https://$href"
    }
}

/** Replaces [start] to [end] with a link to [url] called [title], or the address itself. Null for an empty address. */
internal fun insertLink(
    rich: UiseRichText,
    start: Int,
    end: Int,
    url: String,
    title: String,
): UiseEdit? {
    val href = normalizeLinkHref(url)
    if (href.isEmpty() || uiseInCodeBlock(rich, start) || touchesMention(rich, start, end)) return null
    val text = title.ifBlank { url.trim() }.replace('\n', ' ')
    val styles = caretOrReplacedStyles(rich, start, end).filter { it in EmphasisStyles }.toSet()
    val result = replaceText(rich, start, end, text, styles + UiseRichStyle.Link(href))
    return UiseEdit(result, TextRange(start + text.length))
}

private fun caretOrReplacedStyles(rich: UiseRichText, start: Int, end: Int): Set<UiseRichStyle> =
    if (end > start) replacedStyles(rich, start, end) else caretStyles(rich, start)

/** Takes off the links that the selection touches, the whole of each. */
internal fun removeLink(rich: UiseRichText, selection: TextRange): UiseRichText =
    rich.copy(
        spans =
            rich.spans.filterNot { span ->
                span.style is UiseRichStyle.Link &&
                    if (selection.collapsed) {
                        span.start < selection.start && span.end >= selection.start
                    } else {
                        span.start < selection.max && span.end > selection.min
                    }
            },
    )

// --- Mentions and other insertions ---

/**
 * A mention called [text] of [target], in place of the query at the caret, or of the selection. A space follows it
 * when [trailingSpace] is set and none is there. Null where a mention cannot be: in code, a link or a mention, or
 * for a target with a space.
 */
internal fun insertMention(
    rich: UiseRichText,
    selection: TextRange,
    query: UiseEditorQuery?,
    text: String,
    target: String,
    trailingSpace: Boolean,
): UiseEdit? {
    if (text.isBlank() || target.isEmpty() || target.any(::isSpaceChar)) return null
    val useQuery = query != null && selection.collapsed
    val start = if (useQuery) query!!.start else selection.min
    val end = if (useQuery) selection.start else selection.max
    if (uiseInCodeBlock(rich, start) || touchesMention(rich, start, end)) return null
    if (rich.spans.any { it.style is UiseRichStyle.Link && it.start < start && it.end > start }) return null
    val name = text.replace('\n', ' ')
    val styles = caretStyles(rich, start).filter { it in EmphasisStyles }.toSet()
    var result = replaceText(rich, start, end, name, styles + UiseRichStyle.Mention(target))
    var caret = start + name.length
    if (trailingSpace && (caret >= result.text.length || !isSpaceChar(result.text[caret]))) {
        result = replaceText(result, caret, caret, " ", styles)
        caret++
    }
    return UiseEdit(result, TextRange(caret))
}

/**
 * The [tag] (it has its `#`) in place of the `#word` of [query], the whole word even where the caret is inside it, or
 * of the selection (desktop ME:4362-4381, 8534-8563). It keeps the bold, italic and such of the word, never a link.
 * A space follows it when [trailingSpace] is set and the tag ends its line: in a sentence none is needed. Null where
 * it cannot go: in a code block, a link or a mention.
 */
internal fun insertHashtag(
    rich: UiseRichText,
    selection: TextRange,
    query: UiseEditorQuery?,
    tag: String,
    trailingSpace: Boolean,
): UiseEdit? {
    if (tag.length < 2 || tag.any(::isSpaceChar)) return null
    val word = query?.takeIf { it.trigger == '#' && selection.collapsed }
    val start = word?.start ?: selection.min
    var end = selection.max
    if (word != null) {
        while (end < rich.text.length && isHashtagWordChar(rich.text[end])) end++
    }
    if (uiseInCodeBlock(rich, start) || touchesMention(rich, start, end)) return null
    if (rich.spans.any { it.style is UiseRichStyle.Link && it.start < start && it.end > start }) return null
    val typed = if (word != null) caretStyles(rich, selection.start) else caretOrReplacedStyles(rich, start, end)
    val styles = typed.filter { it in EmphasisStyles }.toSet()
    var result = replaceText(rich, start, end, tag, styles)
    var caret = start + tag.length
    if (trailingSpace && (caret == result.text.length || result.text[caret] == '\n')) {
        result = replaceText(result, caret, caret, " ", styles)
        caret++
    }
    return UiseEdit(result, TextRange(caret))
}

/**
 * [text] in place of the selection, an emoji for example. Inside a mention it goes after it, and a selection that
 * cuts a mention takes the whole of it.
 */
internal fun insertText(
    rich: UiseRichText,
    selection: TextRange,
    text: String,
    pending: Set<UiseRichStyle>?,
): UiseEdit = userEdit(rich, selection, selection.min, selection.max, text, pending)

/**
 * [pasted] with its formatting in place of the selection. The first pasted line joins the line of the caret and
 * takes its format only when that line is empty; the others keep their own, inside the caret's quote.
 */
internal fun insertRich(rich: UiseRichText, selection: TextRange, pasted: UiseRichText): UiseEdit {
    val range = widenToMentions(rich, selection.min, selection.max)
    val at = if (range.collapsed) outOfMention(rich, range.start) else range.start
    val cleared = replaceText(rich, at, if (range.collapsed) at else range.end, "", emptySet())
    if (pasted.text.isEmpty()) return UiseEdit(cleared, TextRange(at))
    val line = cleared.lineIndex(at)
    val target = cleared.lines[line]
    val emptyLine = cleared.lineStart(line) == cleared.lineEnd(line)
    val inserted = replaceText(cleared, at, at, pasted.text, emptySet())
    val spans = inserted.spans + pasted.spans.map { it.copy(start = it.start + at, end = it.end + at) }
    val lines = inserted.lines.toMutableList()
    pasted.lines.forEachIndexed { index, format ->
        if (index == 0 && !emptyLine) return@forEachIndexed
        lines[line + index] = format.copy(quote = (format.quote + target.quote).coerceAtMost(MAX_QUOTE_LEVEL))
    }
    return UiseEdit(UiseRichText(inserted.text, spans, lines), TextRange(at + pasted.text.length))
}

/**
 * The part of [rich] from [start] to [end] with its styles and the formats of its lines, as a copy puts it on the
 * clipboard. A mention that the range cuts keeps its text and is no mention. The first line keeps its format even when
 * the range starts in the middle of it: a paste takes the format of the first line only into an empty line.
 */
internal fun sliceRich(
    rich: UiseRichText,
    start: Int,
    end: Int,
): UiseRichText {
    val from = start.coerceIn(0, rich.text.length)
    val to = end.coerceIn(from, rich.text.length)
    if (from == to) return UiseRichText()
    val spans =
        rich.spans.mapNotNull { span ->
            val spanStart = maxOf(span.start, from)
            val spanEnd = minOf(span.end, to)
            val cut = spanStart != span.start || spanEnd != span.end
            when {
                spanStart >= spanEnd -> null
                cut && span.style is UiseRichStyle.Mention -> null
                else -> UiseRichSpan(span.style, spanStart - from, spanEnd - from)
            }
        }
    val lines = rich.lines.subList(rich.lineIndex(from), rich.lineIndex(to) + 1)
    return UiseRichText(rich.text.substring(from, to), spans, lines)
}

/** Whether [rich] holds formatting that was applied, as opposed to text: a style, a line format, a closed fence or inline code typed as backticks. */
internal fun hasAppliedFormatting(rich: UiseRichText): Boolean =
    rich.spans.isNotEmpty() ||
        rich.lines.any { it != UiseLineFormat() } ||
        uiseFenceRoles(rich).let { roles -> UiseFenceRole.Close in roles || uiseLiteralCodeOf(rich, roles).isNotEmpty() }

// --- State of the formatting at the caret ---

/** What the toolbar shows as on and allows for a selection. */
data class UiseRichFormatState(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val code: Boolean = false,
    /** 0 for no heading. */
    val heading: Int = 0,
    val bulletList: Boolean = false,
    val numberedList: Boolean = false,
    /** The depth of the quote around the first selected line. */
    val quote: Int = 0,
    val codeBlock: Boolean = false,
    val insideLink: Boolean = false,
    val insideMention: Boolean = false,
    val canIndent: Boolean = false,
    val canOutdent: Boolean = false,
)

/**
 * Whether [line] can go one level deeper: a quoted line up to the deepest quote, a list item only under an item
 * above it on its level or deeper, as markdown can say no more.
 */
private fun canIndentLine(
    rich: UiseRichText,
    line: Int,
): Boolean {
    val format = rich.lines[line]
    val level = listLevel(format.kind) ?: return format.quote in 1 until MAX_QUOTE_LEVEL
    if (level >= MAX_LIST_LEVEL) return false
    for (above in line - 1 downTo 0) {
        val other = rich.lines[above]
        val otherLevel = listLevel(other.kind)
        if (otherLevel == null || other.quote != format.quote) return false
        if (!other.continues) return otherLevel >= level
    }
    return false
}

internal fun formatState(rich: UiseRichText, selection: TextRange, pending: Set<UiseRichStyle>?): UiseRichFormatState {
    val atCaret = pending ?: caretStyles(rich, selection.start)
    fun on(style: UiseRichStyle) =
        if (selection.collapsed) style in atCaret else hasStyle(rich, selection.min, selection.max, style)
    val lines = selectedLines(rich, selection)
    val formats = lines.map { rich.lines[it] }
    val first = formats.first()
    return UiseRichFormatState(
        bold = on(UiseRichStyle.Bold),
        italic = on(UiseRichStyle.Italic),
        underline = on(UiseRichStyle.Underline),
        strikethrough = on(UiseRichStyle.Strikethrough),
        code = on(UiseRichStyle.Code),
        heading = (first.kind as? UiseLineKind.Heading)?.level ?: 0,
        bulletList = first.kind is UiseLineKind.Bullet,
        numberedList = first.kind is UiseLineKind.Numbered,
        quote = first.quote,
        codeBlock = uiseInCodeBlock(rich, selection.min),
        insideLink = linkAround(rich, selection) != null,
        insideMention = touchesMention(rich, selection.min, selection.max),
        canIndent = lines.any { canIndentLine(rich, it) },
        canOutdent = formats.any { listLevel(it.kind) != null || it.quote > 0 },
    )
}
