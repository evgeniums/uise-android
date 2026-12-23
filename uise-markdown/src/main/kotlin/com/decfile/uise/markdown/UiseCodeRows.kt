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

package com.decfile.uise.markdown

import androidx.compose.ui.text.AnnotatedString
import com.decfile.uise.markdown.syntax.UiseSyntaxColors
import com.decfile.uise.markdown.syntax.highlightSyntaxRows

/**
 * A piece of code as one text of a list: a line, or a part of a very long one. [endsLine] is false for a part that
 * goes on in the next row, and for the last line.
 */
internal data class CodeRow(val text: String, val endsLine: Boolean)

/** A longer line goes on in the next row: the layout of one very long text is slow, and its width has a limit. */
internal const val MAX_CODE_ROW_CHARS = 1_000

private const val TAB_WIDTH = 4

/** [code] cut into rows. Tabs become spaces up to the next tab stop: Android draws a tab only a few pixels wide. */
internal fun codeRows(code: String): List<CodeRow> {
    val rows = ArrayList<CodeRow>()
    var start = 0
    while (start <= code.length) {
        val newline = code.indexOf('\n', start)
        val end = if (newline < 0) code.length else newline
        val textEnd = if (end > start && code[end - 1] == '\r') end - 1 else end
        val line = expandTabs(code.substring(start, textEnd))
        var at = 0
        while (line.length - at > MAX_CODE_ROW_CHARS) {
            var cut = at + MAX_CODE_ROW_CHARS
            if (line[cut - 1].isHighSurrogate()) cut--
            rows += CodeRow(line.substring(at, cut), endsLine = false)
            at = cut
        }
        rows += CodeRow(line.substring(at), endsLine = newline >= 0)
        start = end + 1
    }
    return rows
}

private fun expandTabs(line: String): String {
    if ('\t' !in line) return line
    return buildString {
        line.forEach { if (it == '\t') repeat(TAB_WIDTH - length % TAB_WIDTH) { append(' ') } else append(it) }
    }
}

/** How many columns of a monospace font [text] takes, about: a letter of an East Asian script takes two. */
internal fun codeColumns(text: String): Int = text.sumOf { if (it.code < FIRST_WIDE_CHAR) 1L.toInt() else 2 }

private const val FIRST_WIDE_CHAR = 0x1100

/** The texts that the list shows for [rows], in the colours of [language]. */
internal fun codeRowTexts(rows: List<CodeRow>, language: String?, colors: UiseSyntaxColors): List<AnnotatedString> =
    // The line break is a part of the text, so that code selected over several rows is copied with its lines.
    highlightSyntaxRows(rows.map { it.text }, language, colors) { if (rows[it].endsLine) "\n" else "" }
