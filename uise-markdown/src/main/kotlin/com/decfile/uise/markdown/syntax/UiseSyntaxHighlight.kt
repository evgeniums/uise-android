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

package com.decfile.uise.markdown.syntax

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle

/** The colours of code; what is none of these keeps the colour of the text. */
@Immutable
data class UiseSyntaxColors(
    val keyword: Color,
    val type: Color,
    val literal: Color,
    val callable: Color,
    val comment: Color,
) {
    fun of(kind: UiseSyntaxKind): Color =
        when (kind) {
            UiseSyntaxKind.Keyword -> keyword
            UiseSyntaxKind.Type -> type
            UiseSyntaxKind.Literal -> literal
            UiseSyntaxKind.Callable -> callable
            UiseSyntaxKind.Comment -> comment
        }

    companion object {
        val Light =
            UiseSyntaxColors(
                keyword = Color(0xFFA626A4),
                type = Color(0xFF0184BC),
                literal = Color(0xFF986801),
                callable = Color(0xFF4078F2),
                comment = Color(0xFFA0A1A7),
            )
        val Dark =
            UiseSyntaxColors(
                keyword = Color(0xFFFF79C6),
                type = Color(0xFF8BE9FD),
                literal = Color(0xFFF1FA8C),
                callable = Color(0xFF50FA7B),
                comment = Color(0xFF6272A4),
            )
    }
}

/**
 * [code] in the colours of [language], the word after the opening fence of a block. Without a language it stays
 * plain; one that is not known gets its strings, numbers and comments coloured.
 */
fun uiseHighlightCode(code: String, language: String?, colors: UiseSyntaxColors): AnnotatedString {
    val found = SyntaxLanguages.find(language) ?: return AnnotatedString(code)
    val builder = AnnotatedString.Builder(code)
    var open: SyntaxOpen? = null
    var start = 0
    while (start <= code.length) {
        val end = code.indexOf('\n', start).let { if (it < 0) code.length else it }
        open =
            tokenizeSyntaxLine(found, code.substring(start, end), open) {
                builder.addStyle(SpanStyle(color = colors.of(it.kind)), start + it.start, start + it.end)
            }
        start = end + 1
    }
    return builder.toAnnotatedString()
}

/** The same for code that is cut into [rows]; [ending] is added after the row of an index. */
internal fun highlightSyntaxRows(
    rows: List<String>,
    language: String?,
    colors: UiseSyntaxColors,
    ending: (Int) -> String,
): List<AnnotatedString> {
    val found = SyntaxLanguages.find(language)
    var open: SyntaxOpen? = null
    return rows.mapIndexed { index, row ->
        val text = row + ending(index)
        if (found == null) return@mapIndexed AnnotatedString(text)
        val builder = AnnotatedString.Builder(text)
        open = tokenizeSyntaxLine(found, row, open) { builder.addStyle(SpanStyle(color = colors.of(it.kind)), it.start, it.end) }
        builder.toAnnotatedString()
    }
}
