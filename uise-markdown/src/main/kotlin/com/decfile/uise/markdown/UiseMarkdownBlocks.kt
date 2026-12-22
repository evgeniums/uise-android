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
import androidx.compose.foundation.clickable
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
private fun MarkdownBlock(block: UiseMarkdownBlock, scope: MarkdownScope, listDepth: Int) {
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
    val dimmed = LocalContentColor.current.copy(alpha = style.quoteTextAlpha)
    Column(
        Modifier.hugWidth().clip(style.codeBlockShape).background(style.codeBlockBackground),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = block.language.orEmpty(),
                modifier = Modifier.weight(1f).padding(start = padding),
                style = UiseTheme.typography.caption,
                color = dimmed,
                maxLines = 1,
            )
            val copyLabel = stringResource(MarkdownR.string.uise_md_copy_code)
            Box(
                Modifier.clip(UiseTheme.shapes.extraSmallShape)
                    .clickable(onClickLabel = copyLabel, role = Role.Button) { scope.onCopy(block.code) }
                    .padding(UiseTheme.spacing.sm),
            ) {
                UiseIcon(R.drawable.uise_ic_copy, copyLabel, size = UiseMarkdownDefaults.CopyIconSize, tint = dimmed)
            }
        }
        // Code keeps its lines: wrapping would break the indentation that carries its structure.
        Text(
            text = block.code,
            modifier =
                Modifier.horizontalScroll(rememberScrollState())
                    .padding(start = padding, end = padding, bottom = padding),
            style = style.textStyle.copy(fontFamily = style.codeFontFamily, textDirection = TextDirection.Ltr),
            softWrap = false,
        )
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
 * The widths of the columns: their natural widths if they fit into [available], otherwise every column gives up
 * a share of what it has beyond its longest word, as a browser lays out a table. A table that does not fit even
 * then scrolls.
 */
internal fun tableColumnWidths(natural: IntArray, minimum: IntArray, available: Int): IntArray {
    val wanted = natural.sum()
    val least = minimum.indices.sumOf { minOf(minimum[it], natural[it]) }
    if (wanted <= available) return natural.copyOf()
    if (least >= available) return IntArray(natural.size) { minOf(minimum[it], natural[it]) }
    val share = (available - least).toDouble() / (wanted - least)
    return IntArray(natural.size) {
        val low = minOf(minimum[it], natural[it])
        low + ((natural[it] - low) * share).toInt()
    }
}

@Composable
private fun TableBlock(table: UiseMarkdownBlock.Table, scope: MarkdownScope) {
    val style = scope.style
    val rows = listOf(table.header) + table.rows
    val columns = table.header.size
    if (columns == 0) return
    val lines = remember { TableLines() }
    val spacing = UiseTheme.spacing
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
            val cap = style.maxTableColumnWidth.roundToPx()
            fun widest(column: Int, intrinsic: (Int) -> Int) =
                rows.indices.maxOf { row -> intrinsic(row * columns + column) }.coerceAtMost(cap)
            val natural = IntArray(columns) { c -> widest(c) { measurables[it].maxIntrinsicWidth(Constraints.Infinity) } }
            val minimum = IntArray(columns) { c -> widest(c) { measurables[it].minIntrinsicWidth(Constraints.Infinity) } }
            val lineSpace = (columns + 1) * border
            val widths = tableColumnWidths(natural, minimum, (lines.available - lineSpace).coerceAtLeast(0))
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
