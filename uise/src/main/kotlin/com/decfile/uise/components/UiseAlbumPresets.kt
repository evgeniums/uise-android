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

package com.decfile.uise.components

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// UiseAlbumLayoutMode.Presets. The arithmetic is integer only: ratios in thousandths, lengths in layout units,
// every division rounds in a fixed direction and every shared length gives its last piece the remainder.
//
// Templates, with each image classed as narrow, square or wide: one image fits its ratio into the box; two
// similar wide ones stack, two similar ones of one class take half each, else a proportional row; three narrow
// ones make a row, a wide first one goes on top of the other two, else a column on the left beside a stack; four:
// a wide first one on top of a row of three, a narrow first one as a column beside a stack of three, else 2x2.
// A template with cells under the minimum, and five or more images, go to a search over rows.

private const val UNIT = 1000L

/** `floor(a / b)` for a positive `b`. */
private fun floorDiv(
    a: Long,
    b: Long,
): Long = Math.floorDiv(a, b)

/** `a / b` rounded half up, for a positive `b`. */
private fun roundDiv(
    a: Long,
    b: Long,
): Long = floorDiv(2 * a + b, 2 * b)

private enum class RatioClass {
    Narrow,
    Square,
    Wide,
}

private class Cell(
    val id: Int,
    val x: Long,
    var y: Long,
    val w: Long,
    var h: Long,
)

private class Block(
    val width: Long,
    var height: Long,
    val cells: List<Cell>,
    var rowHeights: List<Long>,
    /** False where one cell spans every row: such a block bounds its own height as it is built. */
    val rowShaped: Boolean = true,
)

/** Distributes [total] over [weights] in proportion, the last piece taking the remainder. */
private fun share(
    total: Long,
    weights: List<Long>,
): List<Long> {
    var sum = weights.sum()
    if (sum <= 0) sum = 1
    var accumulated = 0L
    var previous = 0L
    return weights.mapIndexed { index, weight ->
        accumulated += weight
        val current = if (index + 1 == weights.size) total else floorDiv(total * accumulated, sum)
        val piece = current - previous
        previous = current
        piece
    }
}

private class PresetAlbum(
    sizes: List<UiseAlbumSize>,
    options: UiseAlbumLayoutOptions,
    private val width: Long,
) {
    private val config = options.presets
    private val n = sizes.size
    private val maxHeight = max(1L, options.maxHeight.toLong())
    private val seam = max(0, options.spacing).toLong()

    /** The aspect ratio of each image, and the same clamped to the range a cell may have. */
    private val ratios: LongArray =
        LongArray(n) { i ->
            val size = sizes[i]
            if (size.isKnown) roundDiv(UNIT * size.width, size.height.toLong()) else UNIT
        }
    private val clamped: LongArray =
        LongArray(n) { i ->
            val minRatio = config.minRatio.toLong()
            ratios[i].coerceIn(minRatio, max(minRatio, config.maxRatio.toLong()))
        }
    private val classes: List<RatioClass> =
        ratios.map { ratio ->
            when {
                ratio <= config.narrowThreshold -> RatioClass.Narrow
                ratio >= config.wideThreshold -> RatioClass.Wide
                else -> RatioClass.Square
            }
        }

    /** Puts the images [ids] in one row at [y] and returns its height. */
    private fun addRow(
        ids: List<Int>,
        y: Long,
        cells: MutableList<Cell>,
    ): Long {
        val available = max(1L, width - (ids.size - 1) * seam)
        val weights = ids.map { clamped[it] }
        val height = max(1L, floorDiv(available * UNIT, weights.sum()))
        val widths = share(available, weights)
        var x = 0L
        ids.forEachIndexed { index, id ->
            cells.add(Cell(id, x, y, max(1L, widths[index]), height))
            x += widths[index] + seam
        }
        return height
    }

    private fun rows(composition: List<Int>): Block {
        val cells = ArrayList<Cell>(n)
        val rowHeights = ArrayList<Long>(composition.size)
        var y = 0L
        var first = 0
        for (count in composition) {
            val height = addRow(List(count) { first + it }, y, cells)
            first += count
            rowHeights.add(height)
            y += height + seam
        }
        return Block(width, y - seam, cells, rowHeights)
    }

    /** The first image across the top, the others in one proportional row below. */
    private fun topPlusRow(): Block {
        val topHeight = max(1L, floorDiv(width * UNIT, clamped[0]))
        val cells = ArrayList<Cell>(n)
        cells.add(Cell(0, 0, 0, width, topHeight))
        val rowHeight = addRow(List(n - 1) { it + 1 }, topHeight + seam, cells)
        return Block(width, topHeight + seam + rowHeight, cells, listOf(topHeight, rowHeight))
    }

    /**
     * The first image as a column on the left, the other `m` stacked on the right at a shared width. The width
     * `wR` of the right column makes both sides equally tall: `H = wL / r0 = wR * q + (m - 1) * s` with
     * `wL = (W - s) - wR` and `q = sum(1 / r)`.
     */
    private fun columnLeft(): Block {
        val m = (n - 1).toLong()
        val inverses = (1 until n).map { floorDiv(UNIT * UNIT, clamped[it]) }
        val q = inverses.sum()
        val numerator = (width - seam) * UNIT * UNIT - clamped[0] * (m - 1) * seam * UNIT
        val denominator = UNIT * UNIT + clamped[0] * q
        var rightWidth = max(1L, floorDiv(numerator, denominator))
        var stackHeight = max(1L, floorDiv(rightWidth * q, UNIT))
        var height = stackHeight + (m - 1) * seam
        if (height > maxHeight) {
            // The column spans every row, so the squeeze cannot fix this one: a shorter stack, more crop.
            stackHeight = max(1L, maxHeight - (m - 1) * seam)
            height = stackHeight + (m - 1) * seam
            rightWidth = max(1L, floorDiv(stackHeight * UNIT, max(1L, q)))
            rightWidth = min(rightWidth, width - seam - 1)
        }
        val leftWidth = max(1L, (width - seam) - rightWidth)

        val cells = ArrayList<Cell>(n)
        cells.add(Cell(0, 0, 0, leftWidth, height))
        val heights = share(stackHeight, inverses)
        var y = 0L
        for (j in 1 until n) {
            val h = max(1L, heights[j - 1])
            cells.add(Cell(j, leftWidth + seam, y, rightWidth, h))
            y += h + seam
        }
        return Block(width, height, cells, listOf(height), rowShaped = false)
    }

    private fun single(): Block {
        var height = floorDiv(width * UNIT, clamped[0])
        var cellWidth = width
        if (height > maxHeight) {
            height = maxHeight
            cellWidth = max(1L, floorDiv(height * clamped[0], UNIT))
        }
        height = max(1L, height)
        return Block(cellWidth, height, listOf(Cell(0, 0, 0, cellWidth, height)), listOf(height))
    }

    private fun pair(): Block {
        val similar = abs(clamped[0] - clamped[1]) <= config.similarThreshold
        val bothWide = classes[0] == RatioClass.Wide && classes[1] == RatioClass.Wide
        return when {
            bothWide && floorDiv(clamped[0] + clamped[1], 2) >= config.stackAverage && similar -> {
                rows(listOf(1, 1))
            }

            classes[0] == classes[1] && similar -> {
                // Exactly half each; the difference of the ratios goes into the crop.
                val u = floorDiv(width - seam, 2)
                val v = (width - seam) - u
                val height = max(1L, min(floorDiv(u * UNIT, clamped[0]), floorDiv(v * UNIT, clamped[1])))
                val cells = listOf(Cell(0, 0, 0, max(1L, u), height), Cell(1, u + seam, 0, max(1L, v), height))
                Block(width, height, cells, listOf(height))
            }

            else -> {
                rows(listOf(2))
            }
        }
    }

    private fun triple(): Block =
        when {
            classes.all { it == RatioClass.Narrow } -> rows(listOf(3))
            classes[0] == RatioClass.Wide -> topPlusRow()
            else -> columnLeft()
        }

    private fun quad(): Block =
        when (classes[0]) {
            RatioClass.Wide -> topPlusRow()
            RatioClass.Narrow -> columnLeft()
            RatioClass.Square -> grid()
        }

    /** Two by two with one shared vertical seam, split by the summed ratios of each column. */
    private fun grid(): Block {
        val r = clamped
        val available = width - seam
        val u = max(1L, floorDiv(available * (r[0] + r[2]), r[0] + r[1] + r[2] + r[3]))
        val v = max(1L, available - u)
        val top = max(1L, min(floorDiv(u * UNIT, r[0]), floorDiv(v * UNIT, r[1])))
        val bottom = max(1L, min(floorDiv(u * UNIT, r[2]), floorDiv(v * UNIT, r[3])))
        val cells =
            listOf(
                Cell(0, 0, 0, u, top),
                Cell(1, u + seam, 0, v, top),
                Cell(2, 0, top + seam, u, bottom),
                Cell(3, u + seam, top + seam, v, bottom),
            )
        return Block(width, top + seam + bottom, cells, listOf(top, bottom))
    }

    private fun template(): Block? =
        when (n) {
            1 -> single()
            2 -> pair()
            3 -> triple()
            4 -> quad()
            else -> null
        }

    /** Only the minimum cell size: a template that is merely too tall is squeezed rather than dropped. */
    private fun isValid(block: Block): Boolean {
        val minWidth = floorDiv(width * config.minCellWidth, UNIT)
        val minHeight = floorDiv(width * config.minCellHeight, UNIT)
        return block.cells.all { it.w >= minWidth && it.h >= minHeight }
    }

    /** Every split of the images into rows within the limits, in lexicographic order, which breaks ties. */
    private fun compositions(): List<List<Int>> {
        val maxRows = max(1, config.maxRows)
        val maxPerRow = max(1, config.maxPerRow)
        val out = ArrayList<List<Int>>()
        val current = ArrayList<Int>()

        fun recurse(
            rest: Int,
            depth: Int,
        ) {
            if (rest == 0) {
                out.add(current.toList())
                return
            }
            if (depth == maxRows || rest > (maxRows - depth).toLong() * maxPerRow) return
            for (count in 1..min(maxPerRow, rest)) {
                current.add(count)
                recurse(rest - count, depth + 1)
                current.removeAt(current.lastIndex)
            }
        }
        recurse(n, 0)
        return out
    }

    private fun cropLoss(
        ratio: Long,
        w: Long,
        h: Long,
    ): Long {
        val aspect = if (h > 0) roundDiv(UNIT * w, h) else UNIT
        val low = max(1L, min(aspect, ratio))
        val high = max(1L, max(aspect, ratio))
        return UNIT - floorDiv(UNIT * low, high)
    }

    private fun penalty(block: Block): Long {
        val aspect = if (block.height > 0) roundDiv(UNIT * block.width, block.height) else UNIT
        val target = max(1L, config.targetAspect.toLong())
        val aspectPenalty = floorDiv(UNIT * max(aspect, target), max(1L, min(aspect, target))) - UNIT

        val averageRow = max(1L, block.rowHeights.sum() / block.rowHeights.size)
        val evenPenalty = floorDiv(UNIT * (block.rowHeights.max() - block.rowHeights.min()), averageRow)

        var cropSum = 0L
        var minimumPenalty = 0L
        val minWidth = max(1L, floorDiv(width * config.minCellWidth, UNIT))
        val minHeight = max(1L, floorDiv(width * config.minCellHeight, UNIT))
        for (cell in block.cells) {
            cropSum += cropLoss(ratios[cell.id], cell.w, cell.h)
            minimumPenalty +=
                floorDiv(UNIT * max(0L, minWidth - cell.w), minWidth) +
                floorDiv(UNIT * max(0L, minHeight - cell.h), minHeight)
        }
        val cropPenalty = cropSum / block.cells.size
        val overPenalty = floorDiv(UNIT * max(0L, block.height - maxHeight), maxHeight)

        return config.weightAspect * aspectPenalty +
            config.weightEven * evenPenalty +
            config.weightCrop * cropPenalty +
            config.weightMinCell * minimumPenalty +
            config.weightOver * overPenalty
    }

    /** Shares the height budget over the rows of a block that is too tall; the widths stay, the crop grows. */
    private fun squeeze(block: Block) {
        if (!block.rowShaped || block.height <= maxHeight) return

        val tops = block.cells.map { it.y }.distinct().sorted()
        val heights = tops.map { y -> block.cells.filter { it.y == y }.maxOf { it.h } }
        val available = max(tops.size.toLong(), maxHeight - (tops.size - 1) * seam)
        val newHeights = share(available, heights).map { max(1L, it) }

        val newTops = LongArray(tops.size)
        var y = 0L
        for (i in tops.indices) {
            newTops[i] = y
            y += newHeights[i] + seam
        }
        for (cell in block.cells) {
            val row = tops.indexOf(cell.y)
            cell.y = newTops[row]
            cell.h = newHeights[row]
        }
        block.rowHeights = newHeights
        block.height = y - seam
    }

    private fun search(): Block {
        var best: Block? = null
        var bestPenalty = 0L
        for (composition in compositions()) {
            val block = rows(composition)
            val penalty = penalty(block)
            // Strictly less: a tie keeps the lexicographically smaller composition.
            if (best == null || penalty < bestPenalty) {
                best = block
                bestPenalty = penalty
            }
        }
        if (best != null) return best

        // More images than maxRows x maxPerRow hold: full rows, squeezed afterwards.
        val perRow = max(1, config.maxPerRow)
        return rows((0 until n step perRow).map { min(perRow, n - it) })
    }

    fun run(): Block {
        val block = template()?.takeIf { isValid(it) } ?: search()
        squeeze(block)
        return block
    }
}

internal fun presetAlbumLayout(
    sizes: List<UiseAlbumSize>,
    options: UiseAlbumLayoutOptions,
): UiseAlbumLayout {
    val ratio = options.devicePixelRatio

    // A lone image that fits the budget at its natural size is laid out by the Wide algorithm: a template would
    // clamp its ratio, then crop and enlarge it to fill the clamped cell.
    if (sizes.size == 1 && ratio > 0) {
        val size = sizes[0]
        if (size.isKnown && size.width / ratio <= options.maxWidth && size.height / ratio <= options.maxHeight) {
            return wideAlbumLayout(sizes, options.copy(mode = UiseAlbumLayoutMode.Wide))
        }
    }

    val width = max(1, options.maxWidth)
    var block = PresetAlbum(sizes, options, width.toLong()).run()

    // As in the Wide mode, an album of nothing but small images is shrunk. Integer geometry cannot be scaled
    // without disturbing the seams, so it is laid out again within a smaller budget.
    if (ratio > 0) {
        var factor = 0.0
        var anyKnown = false
        for (cell in block.cells) {
            val size = sizes[cell.id]
            if (!size.isKnown) continue
            factor = max(factor, size.width / ratio / max(1L, cell.w).toDouble())
            anyKnown = true
        }
        if (anyKnown && factor < 1.0) {
            val floorSide = (if (options.shrinkFloor > 0) options.shrinkFloor else options.minTile).toDouble()
            var lowest = 0.0
            for (cell in block.cells) lowest = max(lowest, floorSide / max(1L, min(cell.w, cell.h)).toDouble())
            factor = min(1.0, max(factor, lowest))
            if (factor < 1.0) {
                val shrunk =
                    options.copy(
                        maxWidth = max(1, roundHalfAway(width * factor)),
                        maxHeight = max(1, roundHalfAway(options.maxHeight * factor)),
                    )
                block = PresetAlbum(sizes, shrunk, shrunk.maxWidth.toLong()).run()
            }
        }
    }

    val rects = arrayOfNulls<UiseAlbumRect>(sizes.size)
    var totalWidth = 0
    var totalHeight = 0
    for (cell in block.cells) {
        val rect = UiseAlbumRect(cell.x.toInt(), cell.y.toInt(), cell.w.toInt(), cell.h.toInt())
        rects[cell.id] = rect
        totalWidth = max(totalWidth, rect.x + rect.width)
        totalHeight = max(totalHeight, rect.y + rect.height)
    }
    return UiseAlbumLayout(rects.map { checkNotNull(it) }, totalWidth, totalHeight)
}
