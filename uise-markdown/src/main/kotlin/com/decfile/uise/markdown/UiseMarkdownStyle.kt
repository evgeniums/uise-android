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
import com.decfile.uise.markdown.syntax.UiseSyntaxColors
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
    /** The colours of the words in a block of code that names its language. */
    val syntaxColors: UiseSyntaxColors = UiseSyntaxColors.Light,
    /** The widest a column of a table that scrolls gets, in characters; its text wraps. */
    val readableTableColumnChars: Int = UiseMarkdownDefaults.READABLE_TABLE_COLUMN_CHARS,
    /** The narrowest a long column gets, in characters, before the table scrolls instead. */
    val minTableColumnChars: Int = UiseMarkdownDefaults.MIN_TABLE_COLUMN_CHARS,
    /** The size of an emoji of a text that is nothing but a few emoji. The system font scale does not change it. */
    val largeEmojiSize: Dp = UiseMarkdownDefaults.LargeEmojiSize,
    /** A style for a link to the given URL on top of [linkColor], for example for the mentions of an app. */
    val linkStyle: (url: String) -> SpanStyle? = { null },
    /** The tint behind what [UiseCodeView] found, and behind the match that is stepped to. */
    val findColor: Color = Color(0x40FFC107),
    val currentFindColor: Color = Color(0x99FFC107),
)

/** Defaults of [UiseMarkdownText]. */
object UiseMarkdownDefaults {
    /** The size of large emoji, as on the desktop. */
    val LargeEmojiSize = 64.dp
    const val READABLE_TABLE_COLUMN_CHARS = 40

    /** Fewer than on the desktop (20): with 20, a table of three columns already scrolls in a bubble of a phone. */
    const val MIN_TABLE_COLUMN_CHARS = 14

    /** The most matches that [uiseFindInCode] takes, as on the desktop. */
    const val MAX_FIND_MATCHES = 5_000

    /** Longer code in a message is shown without colours. */
    internal const val MAX_HIGHLIGHTED_CHARS = 16_000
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
            // Comments take the colour of the text, dimmed: a grey of its own is lost on a coloured bubble.
            syntaxColors =
                (if (light) UiseSyntaxColors.Light else UiseSyntaxColors.Dark).copy(comment = contentColor.copy(alpha = 0.6f)),
            findColor = UiseTheme.colors.primary.copy(alpha = 0.22f),
            currentFindColor = UiseTheme.colors.primary.copy(alpha = 0.45f),
        )
    }
}
