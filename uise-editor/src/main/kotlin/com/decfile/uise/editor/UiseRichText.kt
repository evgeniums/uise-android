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

import androidx.compose.runtime.Immutable

/** The formatting of a run of characters. */
sealed interface UiseRichStyle {
    data object Bold : UiseRichStyle

    data object Italic : UiseRichStyle

    data object Underline : UiseRichStyle

    data object Strikethrough : UiseRichStyle

    /** Inline code. It excludes the emphasis styles. */
    data object Code : UiseRichStyle

    /** A link to [url]. */
    @Immutable
    data class Link(val url: String) : UiseRichStyle

    /**
     * A mention of [target], a whole: it is edited and removed in one piece. It is written as a link with the
     * mention scheme of the editor.
     */
    @Immutable
    data class Mention(val target: String) : UiseRichStyle
}

/** [style] on the characters from [start] (included) to [end] (excluded). */
@Immutable
data class UiseRichSpan(val style: UiseRichStyle, val start: Int, val end: Int)

/** What a line of text is. */
sealed interface UiseLineKind {
    data object Paragraph : UiseLineKind

    /** A heading of [level] 1 to 3 when typed, up to 6 when loaded. */
    @Immutable
    data class Heading(val level: Int) : UiseLineKind

    /** A bulleted list item. [level] counts from 0. [checked] is null unless the item is a task. */
    @Immutable
    data class Bullet(val level: Int = 0, val checked: Boolean? = null) : UiseLineKind

    /** A numbered list item. [start] is the number of the first item of its list. */
    @Immutable
    data class Numbered(val level: Int = 0, val start: Int = 1) : UiseLineKind

    /** A horizontal rule. The line holds no text. */
    data object Divider : UiseLineKind

    /** Source kept as it is, a table for example. It is not escaped when written. */
    data object Raw : UiseLineKind
}

/**
 * The format of a whole line: its [kind] and the depth of quotes around it. A list line that [continues] goes on
 * with the item above it on the same level: it has no bullet or number of its own.
 */
@Immutable
data class UiseLineFormat(
    val kind: UiseLineKind = UiseLineKind.Paragraph,
    val quote: Int = 0,
    val continues: Boolean = false,
)

/** The list level of [kind], or null when it is not a list item. */
internal fun listLevel(kind: UiseLineKind): Int? =
    when (kind) {
        is UiseLineKind.Bullet -> kind.level
        is UiseLineKind.Numbered -> kind.level
        else -> null
    }

/** The deepest list level (counting from 0) that editing makes. */
internal const val MAX_LIST_LEVEL = 7

/** The deepest quote that editing makes, as on the desktop. */
internal const val MAX_QUOTE_LEVEL = 6

/**
 * Formatted text: [text], the styles of runs of it and the format of each of its lines.
 *
 * The given spans and lines are tidied up: spans are clipped to the text and joined, and there is exactly one
 * format for each line of the text.
 */
@Immutable
class UiseRichText(
    val text: String = "",
    spans: List<UiseRichSpan> = emptyList(),
    lines: List<UiseLineFormat> = emptyList(),
) {
    val spans: List<UiseRichSpan> = normalizeSpans(spans, text.length)

    val lines: List<UiseLineFormat> = normalizeLines(lines, text)

    /** The index of the line that holds the character offset [offset]. */
    fun lineIndex(offset: Int): Int {
        var line = 0
        for (i in 0 until offset.coerceIn(0, text.length)) if (text[i] == '\n') line++
        return line
    }

    /** The offset of the first character of line [line]. */
    fun lineStart(line: Int): Int {
        var at = 0
        repeat(line) { at = text.indexOf('\n', at) + 1 }
        return at
    }

    /** The offset after the last character of line [line], before its new line. */
    fun lineEnd(line: Int): Int {
        val end = text.indexOf('\n', lineStart(line))
        return if (end < 0) text.length else end
    }

    fun copy(
        text: String = this.text,
        spans: List<UiseRichSpan> = this.spans,
        lines: List<UiseLineFormat> = this.lines,
    ): UiseRichText = UiseRichText(text, spans, lines)

    override fun equals(other: Any?): Boolean =
        this === other || (other is UiseRichText && text == other.text && spans == other.spans && lines == other.lines)

    override fun hashCode(): Int = 31 * (31 * text.hashCode() + spans.hashCode()) + lines.hashCode()

    override fun toString(): String = "UiseRichText(text=$text, spans=$spans, lines=$lines)"
}

private fun styleOrder(style: UiseRichStyle): Int =
    when (style) {
        UiseRichStyle.Bold -> 0
        UiseRichStyle.Italic -> 1
        UiseRichStyle.Underline -> 2
        UiseRichStyle.Strikethrough -> 3
        UiseRichStyle.Code -> 4
        is UiseRichStyle.Link -> 5
        is UiseRichStyle.Mention -> 6
    }

private fun normalizeSpans(spans: List<UiseRichSpan>, length: Int): List<UiseRichSpan> {
    val result = ArrayList<UiseRichSpan>(spans.size)
    val clipped =
        spans.mapNotNull { span ->
            val start = span.start.coerceIn(0, length)
            val end = span.end.coerceIn(0, length)
            if (start < end) UiseRichSpan(span.style, start, end) else null
        }
    for ((style, sameStyle) in clipped.groupBy { it.style }) {
        var last: UiseRichSpan? = null
        for (span in sameStyle.sortedBy { it.start }) {
            val previous = last
            // Two mentions that touch stay two: each is removed on its own.
            val joins =
                previous != null &&
                    (span.start < previous.end || (span.start == previous.end && style !is UiseRichStyle.Mention))
            last =
                if (joins) {
                    UiseRichSpan(style, previous!!.start, maxOf(previous.end, span.end))
                } else {
                    previous?.let(result::add)
                    span
                }
        }
        last?.let(result::add)
    }
    result.sortWith(compareBy({ it.start }, { styleOrder(it.style) }, { it.end }))
    return result
}

private fun withListLevel(kind: UiseLineKind, level: Int): UiseLineKind =
    when (kind) {
        is UiseLineKind.Bullet -> kind.copy(level = level)
        is UiseLineKind.Numbered -> kind.copy(level = level)
        else -> kind
    }

private fun normalizeLines(lines: List<UiseLineFormat>, text: String): List<UiseLineFormat> {
    val count = text.count { it == '\n' } + 1
    val result = ArrayList<UiseLineFormat>(count)
    var start = 0
    // The levels that have an item above, and whether it is numbered: for the numbers and the continued items.
    val openLevels = HashMap<Int, Boolean>()
    var quote = 0
    for (i in 0 until count) {
        val end = text.indexOf('\n', start).let { if (it < 0) text.length else it }
        var format = lines.getOrElse(i) { UiseLineFormat() }
        // Text typed on a divider makes it an ordinary line.
        if (format.kind == UiseLineKind.Divider && end > start) format = format.copy(kind = UiseLineKind.Paragraph)
        if (format.quote != quote) openLevels.clear()
        quote = format.quote
        val level = listLevel(format.kind)
        when {
            level == null -> {
                if (format.continues) format = format.copy(continues = false)
                openLevels.clear()
            }
            format.continues && level !in openLevels -> format = format.copy(continues = false)
            // A continued line takes the kind of its item, so that equal texts have equal lines.
            format.continues -> {
                val kind = if (openLevels[level] == true) UiseLineKind.Numbered(level) else UiseLineKind.Bullet(level)
                if (format.kind != kind) format = format.copy(kind = kind)
            }
        }
        if (level != null && !format.continues) {
            // A level is never deeper than one below the item above: markdown could not say it.
            val deepest = (openLevels.keys.maxOrNull() ?: -1) + 1
            if (level > deepest) format = format.copy(kind = withListLevel(format.kind, deepest))
            val level = listLevel(format.kind)!!
            val kind = format.kind
            // Only the first item of a numbered list says where it starts.
            if (kind is UiseLineKind.Numbered && openLevels[level] == true && kind.start != 1) {
                format = format.copy(kind = kind.copy(start = 1))
            }
            openLevels.keys.removeAll { it > level }
            openLevels[level] = kind is UiseLineKind.Numbered
        }
        result.add(format)
        start = end + 1
    }
    return result
}
