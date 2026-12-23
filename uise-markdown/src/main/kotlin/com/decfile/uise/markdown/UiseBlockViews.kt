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

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import com.decfile.uise.theme.UiseTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * [code] over the whole space it is given, for a screen of its own; it scrolls, also when it is a large file. The text
 * can be selected. It has no background.
 *
 * Large code shows plain first: its colours are made off the main thread.
 *
 * @param language the word after the opening fence of a block, or the extension of a file; `null` gives no colours.
 * @param wrap breaks long lines; otherwise the code scrolls sideways.
 * @param matches found places to tint, from [uiseFindInCode] of this very [code]; those of another text are not shown.
 * @param currentMatch the number of the match that is tinted more strongly and scrolled to.
 */
@Composable
fun UiseCodeView(
    code: String,
    modifier: Modifier = Modifier,
    language: String? = null,
    wrap: Boolean = false,
    style: UiseMarkdownStyle = UiseMarkdownDefaults.style(),
    contentPadding: PaddingValues = PaddingValues(UiseTheme.spacing.md),
    state: LazyListState = rememberLazyListState(),
    matches: UiseCodeMatches? = null,
    currentMatch: Int = 0,
) {
    val rows = remember(code) { codeRows(code) }
    val texts = rememberCodeTexts(code, rows, language, style)
    val textStyle = style.textStyle.copy(fontFamily = style.codeFontFamily, textDirection = TextDirection.Ltr)
    val sideways = rememberScrollState()
    val found = matches?.takeIf { it.code == code }
    val charWidth = rememberCharWidth(textStyle)
    // Code reads from left to right in every locale.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier) {
            val padding =
                contentPadding.calculateLeftPadding(LayoutDirection.Ltr) + contentPadding.calculateRightPadding(LayoutDirection.Ltr)
            val current = found?.matches?.getOrNull(currentMatch)?.firstOrNull()
            val viewWidth = constraints.maxWidth
            val viewHeight = constraints.maxHeight
            LaunchedEffect(found, currentMatch, wrap) {
                if (current == null) return@LaunchedEffect
                // A third of the way down and from the start, so that what is around it is seen too.
                state.scrollToItem(current.row, -viewHeight / 3)
                if (!wrap) sideways.scrollTo((codeColumns(rows[current.row].text.take(current.start)) * charWidth - viewWidth / 3).toInt())
            }
            val width =
                if (wrap) {
                    Modifier.fillMaxWidth()
                } else {
                    // The width of all the code, not of the rows in view: it must not change while the list scrolls.
                    Modifier.horizontalScroll(sideways).width(maxOf(maxWidth, longestRow(rows, textStyle) + padding))
                }
            SelectionContainer {
                LazyColumn(width, state = state, contentPadding = contentPadding) {
                    items(texts.size) {
                        val text = tinted(texts[it], found?.byRow?.get(it), currentMatch, style)
                        CodeRowText(text, rows[it].endsLine, textStyle, wrap)
                    }
                }
            }
        }
    }
}

private fun tinted(
    text: AnnotatedString,
    parts: List<Pair<Int, CodeFindPart>>?,
    current: Int,
    style: UiseMarkdownStyle,
): AnnotatedString {
    if (parts == null) return text
    return AnnotatedString.Builder(text).apply {
        parts.forEach { (number, part) ->
            val color = if (number == current) style.currentFindColor else style.findColor
            addStyle(SpanStyle(background = color), part.start, part.end)
        }
    }.toAnnotatedString()
}

/** The width of one column of the monospace font, in pixels. */
@Composable
private fun rememberCharWidth(style: TextStyle): Float {
    val measurer = rememberTextMeasurer()
    return remember(measurer, style) { measurer.measure("0".repeat(100), style, softWrap = false).size.width / 100f }
}

@Composable
private fun rememberCodeTexts(
    code: String,
    rows: List<CodeRow>,
    language: String?,
    style: UiseMarkdownStyle,
): List<AnnotatedString> {
    val colors = style.syntaxColors
    val small = code.length <= UiseMarkdownDefaults.MAX_HIGHLIGHTED_CHARS
    val first = remember(rows, language, colors, small) { codeRowTexts(rows, language.takeIf { small }, colors) }
    if (small || language == null) return first
    val coloured by
        produceState<Pair<List<CodeRow>, List<AnnotatedString>>?>(null, rows, language, colors) {
            value = rows to withContext(Dispatchers.Default) { codeRowTexts(rows, language, colors) }
        }
    // Those of other code are not taken for these rows.
    return coloured?.takeIf { it.first === rows }?.second ?: first
}

@Composable
private fun longestRow(rows: List<CodeRow>, style: TextStyle) =
    with(LocalDensity.current) {
        val measurer = rememberTextMeasurer()
        val longest = remember(rows) { rows.maxBy { codeColumns(it.text) }.text }
        // Two pixels against rounding.
        remember(measurer, longest, style, this) { measurer.measure(longest, style, softWrap = false).size.width + 2 }.toDp()
    }

/** One row; the empty line after the line break that ends it takes no height. */
@Composable
private fun CodeRowText(text: AnnotatedString, endsLine: Boolean, style: TextStyle, wrap: Boolean) {
    val holder = remember { RowLayout() }
    Text(
        text = text,
        modifier =
            Modifier.clipToBounds().layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val result = holder.result
                val height =
                    if (endsLine && result != null && result.lineCount > 1) {
                        result.getLineTop(result.lineCount - 1).toInt()
                    } else {
                        placeable.height
                    }
                layout(placeable.width, height) { placeable.place(0, 0) }
            },
        style = style,
        softWrap = wrap,
        onTextLayout = { holder.result = it },
    )
}

private class RowLayout {
    var result: TextLayoutResult? = null
}

/**
 * [table] over the whole space it is given, for a screen of its own; it scrolls down and sideways. Its columns are as
 * wide as is good to read ([UiseMarkdownStyle.readableTableColumnChars]) and are not squeezed below that. The text can
 * be selected. It has no background.
 *
 * @param onCodeClick called by a tap on inline code, with its text; `null`: inline code takes no taps.
 */
@Composable
fun UiseTableView(
    table: UiseMarkdownBlock.Table,
    onLinkClick: (url: String) -> Unit,
    modifier: Modifier = Modifier,
    style: UiseMarkdownStyle = UiseMarkdownDefaults.style(),
    onCodeClick: ((code: String) -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(UiseTheme.spacing.md),
) {
    if (table.header.isEmpty()) return
    val currentLinkClick by rememberUpdatedState(onLinkClick)
    val currentCodeClick by rememberUpdatedState(onCodeClick)
    val codeClicks = onCodeClick != null
    val scope =
        remember(style, codeClicks) {
            MarkdownScope(
                style.copy(minTableColumnChars = style.readableTableColumnChars),
                onLink = { currentLinkClick(it) },
                onCopy = {},
                onCodeClick = if (codeClicks) ({ code -> currentCodeClick?.invoke(code) }) else null,
            )
        }
    val direction = remember(table) { firstStrongDirection(table.toTabSeparated()) }
    CompositionLocalProvider(LocalLayoutDirection provides (direction ?: LocalLayoutDirection.current)) {
        SelectionContainer(modifier.verticalScroll(rememberScrollState()).padding(contentPadding)) { TableGrid(table, scope) }
    }
}
