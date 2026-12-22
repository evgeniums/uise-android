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

import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.insert
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.em

/** How the editor draws its formatting. */
@Immutable
internal data class UiseRichTextLook(
    val linkColor: Color,
    val codeFontFamily: FontFamily,
    val codeBackground: Color,
    /** The text of a block of code and of its fences. */
    val codeBlockColor: Color,
    /** The text of a quote. */
    val quoteColor: Color,
    /** Bullets and numbers of lists. */
    val markerColor: Color,
    /** A mention on top of [linkColor]. */
    val mentionStyle: SpanStyle = SpanStyle(fontWeight = FontWeight.SemiBold),
    /** A style for a link to the given address on top of [linkColor], as messages draw it. */
    val linkStyle: (url: String) -> SpanStyle? = { null },
)

/** The text put before a list line in place of its markdown marker. */
internal fun listMarker(
    format: UiseLineFormat,
    number: Int,
): String {
    if (format.continues) return ""
    return when (val kind = format.kind) {
        is UiseLineKind.Numbered -> "$number.\u2002"
        is UiseLineKind.Bullet ->
            when (kind.checked) {
                true -> "\u2611\u2002"
                false -> "\u2610\u2002"
                null -> (if (kind.level % 2 == 0) "\u2022" else "\u25E6") + "\u2002"
            }
        else -> ""
    }
}

/** The size of a heading of [level] against the text, as the renderer draws it. */
internal fun headingScale(level: Int): Float =
    when (level) {
        1 -> 1.5f
        2 -> 1.25f
        3 -> 1.1f
        else -> 1f
    }

// The indent of one list level or quote, and the room of a list marker for the lines that wrap.
internal const val LEVEL_INDENT_EM = 1.2f
private const val MARKER_EM = 1.4f

/**
 * Where each line of [rich] starts in the text the field shows, its list marker included, and at the end the length
 * of that text. The shown text has no new line at the edges of indented lines, so its lines are found from the model.
 */
internal fun shownLineStarts(
    rich: UiseRichText,
    formatted: Boolean,
): IntArray {
    val roles = uiseFenceRoles(rich)
    val numbers = listNumbers(rich.lines)
    val starts = IntArray(rich.lines.size + 1)
    var at = 0
    var shift = 0
    for (line in rich.lines.indices) {
        starts[line] = at + shift
        if (formatted && roles[line] == UiseFenceRole.None) shift += listMarker(rich.lines[line], numbers[line]).length
        at = rich.text.indexOf('\n', at).let { if (it < 0) rich.text.length else it + 1 }
    }
    starts[rich.lines.size] = rich.text.length + shift
    return starts
}

/** What a new line at the edge of an indented paragraph is shown as. */
private const val PARAGRAPH_EDGE = "\u200B"

/** The indent of a list or quote line, or null for a line that is not indented. The marker hangs: the lines that
 *  wrap, and the lines that continue an item, start after it. */
private fun textIndent(format: UiseLineFormat): TextIndent? {
    val level = listLevel(format.kind)
    val base = (format.quote + (level ?: 0)) * LEVEL_INDENT_EM
    val rest = if (level != null) base + MARKER_EM else base
    if (rest <= 0f) return null
    val first = if (level != null && !format.continues) base else rest
    return TextIndent(firstLine = first.em, restLine = rest.em)
}

/**
 * Draws the editor's model over the plain text of the field: the styles of the runs, headings, list markers that
 * the caret cannot enter, indents of lists and quotes, and blocks of code in the code font. The quote bars, the
 * slabs of code blocks and dividers are drawn behind the text by the field.
 */
internal class UiseRichTextOutput(
    private val state: UiseRichTextEditorState,
    private val look: UiseRichTextLook,
) : OutputTransformation {
    override fun TextFieldBuffer.transformOutput() {
        val text = asCharSequence().toString()
        val formatted = state.mode == UiseEditingMode.Formatted
        val rich = if (formatted) resync(state.richText, text) else UiseRichText(text)
        val roles = uiseFenceRoles(rich)
        val numbers = listNumbers(rich.lines)

        // Markers first, from the last line up, so the offsets above them stay; then a map from the text to the shown.
        val starts = IntArray(rich.lines.size)
        val markers = Array(rich.lines.size) { "" }
        val paragraphs = arrayOfNulls<ParagraphStyle>(rich.lines.size)
        var at = 0
        for (line in rich.lines.indices) {
            starts[line] = at
            at = text.indexOf('\n', at).let { if (it < 0) text.length else it + 1 }
            val format = rich.lines[line]
            if (formatted && roles[line] == UiseFenceRole.None) markers[line] = listMarker(format, numbers[line])
            // Code and a kept table run left to right, as messages draw them, whatever the direction around them.
            val code = roles[line] != UiseFenceRole.None || (formatted && format.kind == UiseLineKind.Raw)
            val indent = if (formatted) textIndent(format) else null
            if (indent != null || code) {
                paragraphs[line] = ParagraphStyle(textIndent = indent, textDirection = if (code) TextDirection.Ltr else TextDirection.Unspecified)
            }
        }
        // An indented or a code line is a paragraph of its own, which its style breaks at its edges. A new line at an
        // edge would lay out one more, empty line, so it is shown as a zero-width space: one character for one, so that
        // no offset moves. The text, the keyboard and a copy keep the new line.
        for (line in 0 until rich.lines.size - 1) {
            if (paragraphs[line] != null || paragraphs[line + 1] != null) replace(starts[line + 1] - 1, starts[line + 1], PARAGRAPH_EDGE)
        }
        for (line in rich.lines.indices.reversed()) if (markers[line].isNotEmpty()) insert(starts[line], markers[line])
        val shifts = IntArray(rich.lines.size)
        var shift = 0
        for (line in rich.lines.indices) {
            shift += markers[line].length
            shifts[line] = shift
        }

        fun shown(offset: Int): Int = offset + shifts[lineOf(starts, offset)]

        for (line in rich.lines.indices) {
            val start = starts[line]
            val end = if (line + 1 < starts.size) starts[line + 1] - 1 else text.length
            val shownStart = start + shifts[line] - markers[line].length
            val shownEnd = end + shifts[line]
            val format = rich.lines[line]
            // The paragraph takes the line's new line (shown as a zero-width space), so an empty line is indented too.
            val paragraphEnd = if (line + 1 < starts.size) shownEnd + 1 else shownEnd
            paragraphs[line]?.let { if (paragraphEnd > shownStart) addStyle(it, shownStart, paragraphEnd) }
            if (roles[line] != UiseFenceRole.None) {
                // Desktop ME:2829-2899: a block of code, fences included, in the code font and colour.
                if (shownEnd > shownStart) addStyle(SpanStyle(fontFamily = look.codeFontFamily, color = look.codeBlockColor), shownStart, shownEnd)
                continue
            }
            if (!formatted) continue
            if (markers[line].isNotEmpty()) {
                addStyle(SpanStyle(color = look.markerColor), shownStart, shownStart + markers[line].length)
            }
            when (val kind = format.kind) {
                is UiseLineKind.Heading ->
                    if (shownEnd > shownStart) {
                        addStyle(SpanStyle(fontSize = headingScale(kind.level).em, fontWeight = FontWeight.Bold), shownStart, shownEnd)
                    }
                UiseLineKind.Raw ->
                    if (shownEnd > shownStart) addStyle(SpanStyle(fontFamily = look.codeFontFamily), shownStart, shownEnd)
                else -> Unit
            }
            if (format.quote > 0 && shownEnd > shownStart) addStyle(SpanStyle(color = look.quoteColor), shownStart, shownEnd)
        }
        if (!formatted) return

        // Inline code typed as backticks, in the code font and colour of a block of code, the backticks kept (desktop
        // ME:highlightLiteralCodeSpans). After the lines, so that it wins over the quote colour; the styles of the runs
        // follow, and a link or a mention that overlaps is not inline code (see uiseLiteralCodeOf).
        for (code in uiseLiteralCodeOf(rich, roles)) {
            addStyle(SpanStyle(fontFamily = look.codeFontFamily, color = look.codeBlockColor), shown(code.start), shown(code.end))
        }

        // Styles per piece of text with one set of them, so that an underline and a line through are both drawn.
        val cuts = sortedSetOf(0, text.length)
        for (span in rich.spans) {
            cuts += span.start
            cuts += span.end
        }
        cuts.toList().zipWithNext { start, end ->
            val active = rich.spans.filter { it.start <= start && it.end >= end }
            if (active.isEmpty()) return@zipWithNext
            // A piece never holds a new line in the middle of its styles' lines: split at each.
            var from = start
            while (from < end) {
                val newline = text.indexOf('\n', from).let { if (it < 0 || it >= end) end else it }
                if (newline > from) addStyle(spanStyle(active.map { it.style }, state.options.mentionScheme), shown(from), shown(from) + (newline - from))
                from = newline + 1
            }
        }
    }

    private fun spanStyle(
        styles: List<UiseRichStyle>,
        mentionScheme: String?,
    ): SpanStyle {
        val decorations =
            buildList {
                if (UiseRichStyle.Underline in styles) add(TextDecoration.Underline)
                if (UiseRichStyle.Strikethrough in styles) add(TextDecoration.LineThrough)
            }
        val code = UiseRichStyle.Code in styles
        val linked = styles.any { it is UiseRichStyle.Link || it is UiseRichStyle.Mention }
        val base =
            SpanStyle(
                fontWeight = if (UiseRichStyle.Bold in styles) FontWeight.Bold else null,
                fontStyle = if (UiseRichStyle.Italic in styles) FontStyle.Italic else null,
                fontFamily = if (code) look.codeFontFamily else null,
                background = if (code) look.codeBackground else Color.Unspecified,
                color = if (linked) look.linkColor else Color.Unspecified,
                textDecoration = if (decorations.isEmpty()) null else TextDecoration.combine(decorations),
            )
        val url =
            styles.firstNotNullOfOrNull { style ->
                when (style) {
                    is UiseRichStyle.Link -> style.url
                    is UiseRichStyle.Mention -> mentionScheme?.let { "$it:${style.target}" }
                    else -> null
                }
            }
        val mention = if (styles.any { it is UiseRichStyle.Mention }) base.merge(look.mentionStyle) else base
        return url?.let(look.linkStyle)?.let(mention::merge) ?: mention
    }
}

/** The line of [offset], from the line starts [starts]. */
private fun lineOf(
    starts: IntArray,
    offset: Int,
): Int {
    var low = 0
    var high = starts.size - 1
    while (low < high) {
        val middle = (low + high + 1) / 2
        if (starts[middle] <= offset) low = middle else high = middle - 1
    }
    return low
}
