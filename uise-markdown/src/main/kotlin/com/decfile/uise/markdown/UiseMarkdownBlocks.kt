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

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.isSpecified
import com.decfile.uise.R
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.theme.UiseTheme
import com.decfile.uise.markdown.syntax.uiseHighlightCode
import kotlin.math.roundToInt
import com.decfile.uise.markdown.R as MarkdownR

/** What every block needs. The callbacks read the latest ones of the caller. */
@Stable
internal class MarkdownScope(
    val style: UiseMarkdownStyle,
    val onLink: (String) -> Unit,
    val onCopy: (String) -> Unit,
    val onLinkLongClick: ((String) -> Unit)? = null,
    /** A tap on inline code, with its text; `null` leaves inline code as plain styled text. */
    val onCodeClick: ((String) -> Unit)? = null,
    val onCopyTable: (UiseMarkdownBlock.Table) -> Unit = {},
    /** Opens a table or a block of code larger; `null` leaves out the button. */
    val onExpand: ((UiseMarkdownBlock) -> Unit)? = null,
    /** A long press on a button of a table or a block of code. */
    val onButtonLongClick: (() -> Unit)? = null,
)

/** A text whose links take long presses when the caller asked for them. */
@Composable
private fun LinkText(text: AnnotatedString, scope: MarkdownScope, modifier: Modifier, style: TextStyle) {
    val longClick = scope.onLinkLongClick
    if (longClick == null) {
        Text(text, modifier = modifier, style = style)
        return
    }
    val layout = remember { LayoutHolder() }
    Text(
        text,
        modifier = modifier.uiseLinkLongClick(layout::get, longClick),
        style = style,
        onTextLayout = { layout.result = it },
    )
}

private class LayoutHolder {
    var result: TextLayoutResult? = null

    fun get() = result
}

/**
 * As wide as the content wants, at most the width given. Unlike `width(IntrinsicSize.Max)` it clamps before it
 * measures: a very long line or code block has an intrinsic width that `Constraints` cannot hold.
 */
internal fun Modifier.hugWidth(): Modifier =
    layout { measurable, constraints ->
        val inner =
            if (constraints.hasBoundedWidth) {
                val wanted =
                    measurable.maxIntrinsicWidth(constraints.maxHeight)
                        .coerceIn(constraints.minWidth, constraints.maxWidth)
                constraints.copy(minWidth = wanted, maxWidth = wanted)
            } else {
                constraints
            }
        val placeable = measurable.measure(inner)
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

/** Blocks in a column as wide as the widest of them; one paragraph alone is just its text. */
@Composable
internal fun MarkdownBlocks(
    blocks: List<UiseMarkdownBlock>,
    scope: MarkdownScope,
    modifier: Modifier = Modifier,
    listDepth: Int = 0,
) {
    val single = blocks.singleOrNull()
    if (single is UiseMarkdownBlock.Paragraph) {
        InlineText(single.content, scope, modifier)
        return
    }
    Column(
        modifier = modifier.hugWidth(),
        verticalArrangement = Arrangement.spacedBy(scope.style.blockSpacing),
    ) {
        blocks.forEach { MarkdownBlock(it, scope, listDepth) }
    }
}

@Composable
internal fun MarkdownBlock(block: UiseMarkdownBlock, scope: MarkdownScope, listDepth: Int) {
    when (block) {
        is UiseMarkdownBlock.Paragraph -> InlineText(block.content, scope)
        is UiseMarkdownBlock.Heading -> InlineText(block.content, scope, heading = block.level)
        is UiseMarkdownBlock.Code -> CodeBlock(block, scope)
        is UiseMarkdownBlock.Quote -> QuoteBlock(block, scope, listDepth)
        is UiseMarkdownBlock.ListBlock -> ListBlock(block, scope, listDepth)
        is UiseMarkdownBlock.Table -> TableBlock(block, scope)
        UiseMarkdownBlock.Divider ->
            Box(
                Modifier.fillMaxWidth()
                    .height(UiseMarkdownDefaults.DividerThickness)
                    .background(scope.style.dividerColor),
            )
    }
}

/** h1 and h2 are larger, as on the desktop; every heading is bold. */
private fun headingScale(level: Int) =
    when (level) {
        1 -> 1.5f
        2 -> 1.2f
        else -> 1f
    }

@Composable
private fun InlineText(content: UiseInlineText, scope: MarkdownScope, modifier: Modifier = Modifier, heading: Int = 0) {
    val text = remember(content, scope) { content.toAnnotatedString(scope.style, scope.onLink, scope.onCodeClick) }
    // A paragraph in another script than the rest of the message takes its own direction.
    val base = scope.style.textStyle.copy(textDirection = TextDirection.Content)
    val textStyle =
        if (heading == 0) {
            base
        } else {
            val scale = headingScale(heading)
            base.copy(
                fontWeight = FontWeight.Bold,
                fontSize = base.fontSize * scale,
                lineHeight = if (base.lineHeight.isSpecified) base.lineHeight * scale else base.lineHeight,
            )
        }
    LinkText(text, scope, modifier, textStyle)
}

/** Code is always left to right. */
@Composable
private fun CodeBlock(block: UiseMarkdownBlock.Code, scope: MarkdownScope) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { CodeSlab(block, scope) }
}

@Composable
private fun CodeSlab(block: UiseMarkdownBlock.Code, scope: MarkdownScope) {
    val style = scope.style
    val padding = style.codeBlockPadding
    val code =
        remember(block, style.syntaxColors) {
            // Longer code stays plain: the colours are made while the list scrolls.
            val language = block.language.takeIf { block.code.length <= UiseMarkdownDefaults.MAX_HIGHLIGHTED_CHARS }
            uiseHighlightCode(block.code, language, style.syntaxColors)
        }
    Column(
        Modifier.hugWidth().clip(style.codeBlockShape).background(style.codeBlockBackground),
    ) {
        BlockStrip(
            title = block.language.orEmpty(),
            copyLabel = stringResource(MarkdownR.string.uise_md_copy_code),
            onCopy = { scope.onCopy(block.code) },
            expandLabel = stringResource(MarkdownR.string.uise_md_expand_code),
            onExpand = scope.onExpand?.let { expand -> { expand(block) } },
            scope = scope,
        )
        // Code keeps its lines: wrapping would break the indentation that carries its structure.
        Text(
            text = code,
            modifier =
                Modifier.horizontalScroll(rememberScrollState())
                    .padding(start = padding, end = padding, bottom = padding),
            style = style.textStyle.copy(fontFamily = style.codeFontFamily, textDirection = TextDirection.Ltr),
            softWrap = false,
        )
    }
}

/** The row above a table or a block of code: its title and the buttons. It does not scroll with the content. */
@Composable
private fun BlockStrip(
    title: String,
    copyLabel: String,
    onCopy: () -> Unit,
    expandLabel: String,
    onExpand: (() -> Unit)?,
    scope: MarkdownScope,
) {
    val dimmed = LocalContentColor.current.copy(alpha = scope.style.quoteTextAlpha)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            modifier = Modifier.weight(1f).padding(start = scope.style.codeBlockPadding),
            style = UiseTheme.typography.caption,
            color = dimmed,
            maxLines = 1,
        )
        StripButton(R.drawable.uise_ic_copy, copyLabel, dimmed, scope.onButtonLongClick, onCopy)
        if (onExpand != null) StripButton(R.drawable.uise_ic_maximize, expandLabel, dimmed, scope.onButtonLongClick, onExpand)
    }
}

/** 48 dp wide; Compose extends the touch area of the low row to 48 dp. */
@Composable
private fun StripButton(icon: Int, label: String, tint: Color, onLongClick: (() -> Unit)?, onClick: () -> Unit) {
    Box(
        Modifier.clip(UiseTheme.shapes.extraSmallShape)
            .combinedClickable(onClickLabel = label, role = Role.Button, onLongClick = onLongClick, onClick = onClick)
            .padding(horizontal = UiseTheme.spacing.lg, vertical = UiseTheme.spacing.sm),
    ) {
        UiseIcon(icon, label, size = UiseMarkdownDefaults.CopyIconSize, tint = tint)
    }
}

@Composable
private fun QuoteBlock(block: UiseMarkdownBlock.Quote, scope: MarkdownScope, listDepth: Int) {
    val style = scope.style
    val bar = UiseMarkdownDefaults.QuoteBarWidth
    // The bar is drawn, not laid out: a row of intrinsic height would measure the whole quote twice.
    val modifier =
        Modifier.drawBehind {
            val width = bar.toPx()
            val x = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
            drawRect(style.quoteBarColor, Offset(x, 0f), Size(width, size.height))
        }.padding(start = bar + UiseTheme.spacing.sm)
    CompositionLocalProvider(
        LocalContentColor provides LocalContentColor.current.copy(alpha = style.quoteTextAlpha),
    ) {
        MarkdownBlocks(block.blocks, scope, modifier, listDepth)
    }
}

private val bullets = listOf("\u2022", "\u25E6", "\u25AA")
private const val UNCHECKED = "\u2610"
private const val CHECKED = "\u2612"

@Composable
private fun ListBlock(block: UiseMarkdownBlock.ListBlock, scope: MarkdownScope, listDepth: Int) {
    val textStyle = scope.style.textStyle
    val markers =
        block.items.indices.map { index ->
            if (block.ordered) "${block.start.toLong() + index}." else bullets[listDepth % bullets.size]
        }
    // Every marker of a list gets the width of the widest, so that the items line up.
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val markerWidth =
        remember(markers.maxBy { it.length }, textStyle, density) {
            with(density) { measurer.measure(markers.maxBy { it.length }, textStyle).size.width.toDp() }
        }
    val spacing = UiseTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
        block.items.forEachIndexed { index, item ->
            Row {
                Text(
                    text = markers[index],
                    modifier = Modifier.width(markerWidth),
                    style = textStyle,
                    textAlign = TextAlign.End,
                )
                Text(
                    text = item.checked?.let { if (it) CHECKED else UNCHECKED }.orEmpty(),
                    modifier = Modifier.padding(start = spacing.xs, end = spacing.xs),
                    style = textStyle,
                )
                MarkdownBlocks(item.blocks, scope, Modifier.weight(1f, fill = false), listDepth + 1)
            }
        }
    }
}

/**
 * The width the table is given, read before the scrolling container hides it; and where its lines go, written
 * while it is measured and read when it is drawn.
 */
private class TableLines {
    var available = Constraints.Infinity
    var columns = IntArray(0)
    var rows = IntArray(0)
}

/**
 * The widths of the columns of a table that is given [available] pixels.
 *
 * - It keeps its [natural] widths, every cell on one line, if they fit.
 * - Otherwise its long columns wrap: they give up a share of what they have beyond [fit].
 * - If it does not fit even with every column at [fit], it is not squeezed: its columns are at most [readable] wide,
 *   and it scrolls.
 *
 * A column is never narrower than its longest word ([minimum]), unless that word alone is wider than [readable].
 */
internal fun tableColumnWidths(natural: IntArray, minimum: IntArray, readable: Int, fit: Int, available: Int): IntArray {
    fun limited(limit: Int) =
        IntArray(natural.size) { minOf(natural[it], maxOf(minOf(limit, readable), minOf(minimum[it], readable))) }
    val wanted = natural.sumOf { it.toLong() }
    if (wanted <= available) return natural.copyOf()
    val least = limited(fit)
    val leastSum = least.sumOf { it.toLong() }
    if (leastSum > available) return limited(readable)
    val share = (available - leastSum).toDouble() / (wanted - leastSum)
    return IntArray(natural.size) { least[it] + ((natural[it] - least[it]) * share).toInt() }
}

private const val LETTERS = "abcdefghijklmnopqrstuvwxyz"

/** No cell is measured wider than this: `Constraints` cannot hold the width of a very long line. */
private const val MAX_CELL_WIDTH = 20_000

/** A readable column takes at most this share of the space, so that the next one shows that there is more. */
private const val READABLE_SHARE = 0.75f

@Composable
private fun TableBlock(table: UiseMarkdownBlock.Table, scope: MarkdownScope) {
    if (table.header.isEmpty()) return
    Column(Modifier.hugWidth()) {
        BlockStrip(
            title = "",
            copyLabel = stringResource(MarkdownR.string.uise_md_copy_table),
            onCopy = { scope.onCopyTable(table) },
            expandLabel = stringResource(MarkdownR.string.uise_md_expand_table),
            onExpand = scope.onExpand?.let { expand -> { expand(table) } },
            scope = scope,
        )
        TableGrid(table, scope)
    }
}

@Composable
internal fun TableGrid(table: UiseMarkdownBlock.Table, scope: MarkdownScope) {
    val style = scope.style
    val rows = listOf(table.header) + table.rows
    val columns = table.header.size
    val lines = remember { TableLines() }
    val spacing = UiseTheme.spacing
    // The limits of the columns are in characters of an average width, so they follow the font and its scale.
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val charWidth =
        remember(measurer, style.textStyle, density) { measurer.measure(LETTERS, style.textStyle).size.width / LETTERS.length.toFloat() }
    Box(
        Modifier.layout { measurable, constraints ->
            lines.available = constraints.maxWidth
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        }.horizontalScroll(rememberScrollState()),
    ) {
        Layout(
            content = {
                rows.forEachIndexed { row, cells ->
                    cells.forEach { cell ->
                        val text = remember(cell, scope) { cell.toAnnotatedString(style, scope.onLink, scope.onCodeClick) }
                        val cellStyle = style.textStyle.copy(textDirection = TextDirection.Content)
                        LinkText(
                            text = text,
                            scope = scope,
                            modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs),
                            style = if (row == 0) cellStyle.copy(fontWeight = FontWeight.Bold) else cellStyle,
                        )
                    }
                }
            },
            modifier =
                Modifier.drawBehind {
                    // A line of one pixel starts at every edge; right to left, the columns are mirrored.
                    val line = 1f
                    val mirrored = layoutDirection == LayoutDirection.Rtl
                    if (lines.rows.size > 1) {
                        drawRect(
                            style.tableHeaderBackground,
                            topLeft = Offset(0f, lines.rows[0].toFloat()),
                            size = Size(size.width, (lines.rows[1] - lines.rows[0]).toFloat()),
                        )
                    }
                    lines.columns.forEach { edge ->
                        val x = if (mirrored) size.width - edge - line else edge.toFloat()
                        drawRect(style.tableBorderColor, Offset(x, 0f), Size(line, size.height))
                    }
                    lines.rows.forEach { edge ->
                        drawRect(style.tableBorderColor, Offset(0f, edge.toFloat()), Size(size.width, line))
                    }
                },
        ) { measurables, _ ->
            val border = 1
            val padding = 2 * spacing.sm.roundToPx()
            fun widest(column: Int, intrinsic: (Int) -> Int) =
                rows.indices.maxOf { row -> intrinsic(row * columns + column) }.coerceAtMost(MAX_CELL_WIDTH)
            val natural = IntArray(columns) { c -> widest(c) { measurables[it].maxIntrinsicWidth(Constraints.Infinity) } }
            val minimum = IntArray(columns) { c -> widest(c) { measurables[it].minIntrinsicWidth(Constraints.Infinity) } }
            val lineSpace = (columns + 1) * border
            val available = (lines.available - lineSpace).coerceAtLeast(0)
            val readable =
                minOf(style.readableTableColumnChars * charWidth, available * READABLE_SHARE).roundToInt() + padding
            val fit = (style.minTableColumnChars * charWidth).roundToInt() + padding
            val widths = tableColumnWidths(natural, minimum, readable, fit, available)
            val placeables = measurables.mapIndexed { index, it -> it.measure(Constraints.fixedWidth(widths[index % columns])) }
            val heights = IntArray(rows.size) { row -> (0 until columns).maxOf { placeables[row * columns + it].height } }
            // Edge i is where the line before column (row) i starts; the cell follows the line.
            val columnEdges = IntArray(columns + 1)
            for (column in 0 until columns) columnEdges[column + 1] = columnEdges[column] + border + widths[column]
            val rowEdges = IntArray(rows.size + 1)
            for (row in rows.indices) rowEdges[row + 1] = rowEdges[row] + border + heights[row]
            lines.columns = columnEdges
            lines.rows = rowEdges
            // The last edges are the right and bottom lines.
            layout(columnEdges.last() + border, rowEdges.last() + border) {
                placeables.forEachIndexed { index, placeable ->
                    placeable.placeRelative(columnEdges[index % columns] + border, rowEdges[index / columns] + border)
                }
            }
        }
    }
}
