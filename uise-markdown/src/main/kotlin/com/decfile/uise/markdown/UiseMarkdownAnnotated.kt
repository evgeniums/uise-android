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
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration

/**
 * This text as an [AnnotatedString] drawn in [style]. Every link calls [onLinkClick] with its URL; with `null`,
 * links are coloured but do nothing.
 */
fun UiseInlineText.toAnnotatedString(
    style: UiseMarkdownStyle,
    onLinkClick: ((url: String) -> Unit)? = null,
): AnnotatedString =
    buildAnnotatedString {
        append(text)
        val length = text.length
        fun clamp(value: Int) = value.coerceIn(0, length)

        // Styles are added per piece of text that has one set of them, so that an underline and a line through
        // the same characters are both drawn.
        val cuts = sortedSetOf(0, length)
        styles.forEach { cuts += clamp(it.start); cuts += clamp(it.end) }
        links.forEach { cuts += clamp(it.start); cuts += clamp(it.end) }
        cuts.zipWithNext { start, end ->
            val active = styles.filter { it.start <= start && it.end >= end }.mapTo(HashSet()) { it.style }
            // As on the desktop, a link is not underlined again.
            if (links.any { it.start <= start && it.end >= end }) active -= UiseInlineStyle.Underline
            if (active.isNotEmpty()) addStyle(spanStyle(active, style), start, end)
        }

        for (link in links) {
            val start = clamp(link.start)
            val end = clamp(link.end)
            if (start >= end) continue
            val linkSpan = SpanStyle(color = style.linkColor).merge(style.linkStyle(link.url))
            val styles =
                TextLinkStyles(
                    style = linkSpan,
                    pressedStyle = linkSpan.merge(SpanStyle(background = style.linkColor.copy(alpha = 0.12f))),
                )
            val listener = onLinkClick?.let { click -> { _: LinkAnnotation -> click(link.url) } }
            addLink(LinkAnnotation.Clickable(tag = link.url, styles = styles, linkInteractionListener = listener), start, end)
        }
    }

private fun spanStyle(styles: Set<UiseInlineStyle>, style: UiseMarkdownStyle): SpanStyle {
    val decorations = buildList {
        if (UiseInlineStyle.Underline in styles) add(TextDecoration.Underline)
        if (UiseInlineStyle.Strikethrough in styles) add(TextDecoration.LineThrough)
    }
    val code = UiseInlineStyle.Code in styles
    return SpanStyle(
        fontWeight = if (UiseInlineStyle.Bold in styles) FontWeight.Bold else null,
        fontStyle = if (UiseInlineStyle.Italic in styles) FontStyle.Italic else null,
        fontFamily = if (code) style.codeFontFamily else null,
        background = if (code) style.codeBackground else androidx.compose.ui.graphics.Color.Unspecified,
        textDecoration = if (decorations.isEmpty()) null else TextDecoration.combine(decorations),
    )
}
