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

import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseTheme

/**
 * How [UiseMarkdownText] draws a text. [UiseMarkdownDefaults.style] makes one from the theme; the translucent
 * colours are made from the content colour, so that one style reads on every bubble colour.
 */
@Immutable
data class UiseMarkdownStyle(
    /** The text. Leave its colour unspecified: the text takes `LocalContentColor`, and a quote dims it. */
    val textStyle: TextStyle,
    val linkColor: Color,
    /** Behind inline code. */
    val codeBackground: Color,
    /** Behind a block of code. */
    val codeBlockBackground: Color,
    val codeFontFamily: FontFamily,
    val quoteBarColor: Color,
    /** The opacity of the text in a quote. */
    val quoteTextAlpha: Float,
    val tableBorderColor: Color,
    val tableHeaderBackground: Color,
    val dividerColor: Color,
    /** Between paragraphs, headings, lists and other blocks. */
    val blockSpacing: Dp,
    val codeBlockPadding: Dp,
    val codeBlockShape: Shape,
    /** A table column is never wider than this; its text wraps. A wider table scrolls. */
    val maxTableColumnWidth: Dp = UiseMarkdownDefaults.MaxTableColumnWidth,
    /** The size of an emoji of a text that is nothing but a few emoji. The system font scale does not change it. */
    val largeEmojiSize: Dp = UiseMarkdownDefaults.LargeEmojiSize,
    /** A style for a link to the given URL on top of [linkColor], for example for the mentions of an app. */
    val linkStyle: (url: String) -> SpanStyle? = { null },
)

/** Defaults of [UiseMarkdownText]. */
object UiseMarkdownDefaults {
    /** The size of large emoji, as on the desktop. */
    val LargeEmojiSize = 64.dp
    val MaxTableColumnWidth = 280.dp
    val CopyIconSize = 16.dp
    val QuoteBarWidth = 3.dp
    val DividerThickness = 1.dp

    /** The default options as one instance, so that a text is not parsed again on every recomposition. */
    val Options = UiseMarkdownOptions()

    /** The style of the theme for text in [contentColor], the colour of the text around it. */
    @Composable
    fun style(contentColor: Color = LocalContentColor.current): UiseMarkdownStyle {
        val light = UiseTheme.colors.isLight
        val spacing = UiseTheme.spacing
        return UiseMarkdownStyle(
            textStyle = UiseTheme.typography.message,
            linkColor = UiseTheme.colors.primary,
            codeBackground = contentColor.copy(alpha = if (light) 0.06f else 0.10f),
            codeBlockBackground = contentColor.copy(alpha = if (light) 0.05f else 0.08f),
            codeFontFamily = FontFamily.Monospace,
            quoteBarColor = contentColor.copy(alpha = if (light) 0.25f else 0.35f),
            quoteTextAlpha = if (light) 0.65f else 0.75f,
            tableBorderColor = contentColor.copy(alpha = if (light) 0.14f else 0.18f),
            tableHeaderBackground = contentColor.copy(alpha = if (light) 0.04f else 0.06f),
            dividerColor = contentColor.copy(alpha = if (light) 0.20f else 0.25f),
            blockSpacing = spacing.sm,
            codeBlockPadding = spacing.sm,
            codeBlockShape = UiseTheme.shapes.extraSmallShape,
        )
    }
}
