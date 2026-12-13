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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min

// The invariants of an album layout, as uise-desktop's tests state them.

internal fun size(
    width: Int,
    height: Int,
) = UiseAlbumSize(width, height)

internal val UiseAlbumRect.shortSide: Int get() = min(width, height)

internal val UiseAlbumRect.area: Double get() = width.toDouble() * height

private fun UiseAlbumRect.overlaps(other: UiseAlbumRect) =
    x < other.x + other.width && other.x < x + width && y < other.y + other.height && other.y < y + height

/** Every tile has a size, no two overlap, their bounds are the album, and both budgets hold. */
private fun checkGeometry(
    layout: UiseAlbumLayout,
    options: UiseAlbumLayoutOptions,
    what: String,
) {
    val rects = layout.rects
    assertTrue(what, rects.isNotEmpty())
    for ((i, rect) in rects.withIndex()) {
        assertTrue("$what: tile $i is empty", rect.width > 0 && rect.height > 0)
        assertTrue("$what: tile $i is outside", rect.x >= 0 && rect.y >= 0)
        for (j in i + 1 until rects.size) {
            assertTrue("$what: tiles $i and $j overlap", !rect.overlaps(rects[j]))
        }
    }
    assertEquals(what, rects.maxOf { it.x + it.width }, layout.width)
    assertEquals(what, rects.maxOf { it.y + it.height }, layout.height)
    assertTrue("$what: width ${layout.width}", layout.width <= options.maxWidth)
    assertTrue("$what: height ${layout.height}", layout.height <= options.maxHeight)
}

/** Every tile has the aspect ratio of its image to within one unit per side. */
internal fun checkAspects(
    layout: UiseAlbumLayout,
    sizes: List<UiseAlbumSize>,
    what: String = "",
) {
    for ((i, rect) in layout.rects.withIndex()) {
        val tile = rect.width.toDouble() / rect.height
        val image = if (sizes[i].isKnown) sizes[i].width.toDouble() / sizes[i].height else 1.0
        val tolerance = ln(1.0 + 2.0 / rect.shortSide)
        assertTrue("$what: tile $i is $tile, its image $image", abs(ln(tile / image)) <= tolerance)
    }
}

private enum class Edge { Left, Right, Top, Bottom }

/**
 * An edge of tile `i` lies on the border of the album, or is covered along its whole length, but for the
 * crossings of perpendicular seams, by neighbours whose facing edge is exactly `spacing` away.
 */
private fun isCovered(
    layout: UiseAlbumLayout,
    i: Int,
    edge: Edge,
    spacing: Int,
): Boolean {
    val rect = layout.rects[i]
    val onBorder =
        when (edge) {
            Edge.Left -> rect.x == 0
            Edge.Right -> rect.x + rect.width == layout.width
            Edge.Top -> rect.y == 0
            Edge.Bottom -> rect.y + rect.height == layout.height
        }
    if (onBorder) return true

    val vertical = edge == Edge.Left || edge == Edge.Right
    val segments =
        layout.rects
            .filterIndexed { j, other ->
                j != i &&
                    when (edge) {
                        Edge.Left -> other.x + other.width + spacing == rect.x
                        Edge.Right -> other.x == rect.x + rect.width + spacing
                        Edge.Top -> other.y + other.height + spacing == rect.y
                        Edge.Bottom -> other.y == rect.y + rect.height + spacing
                    }
            }.map { if (vertical) it.y to it.y + it.height else it.x to it.x + it.width }
            .sortedBy { it.first }
    if (segments.isEmpty()) return false

    val low = if (vertical) rect.y else rect.x
    val high = if (vertical) rect.y + rect.height else rect.x + rect.width
    if (segments.first().first > low) return false
    var covered = low
    for ((start, end) in segments) {
        if (start > covered + spacing && covered < high) return false
        covered = max(covered, end)
    }
    return covered >= high
}

/** No gaps but the seams. */
private fun checkGapless(
    layout: UiseAlbumLayout,
    spacing: Int,
    what: String,
) {
    for (i in layout.rects.indices) {
        for (edge in Edge.entries) {
            assertTrue("$what: gap at the $edge edge of tile $i", isCovered(layout, i, edge, spacing))
        }
    }
}

/** For `i < j` tile `j` is entirely to the right of tile `i`, or entirely below it. */
private fun checkOrder(
    layout: UiseAlbumLayout,
    spacing: Int,
    what: String,
) {
    val rects = layout.rects
    for (i in rects.indices) {
        for (j in i + 1 until rects.size) {
            val a = rects[i]
            val b = rects[j]
            val rightOf = b.x >= a.x + a.width + spacing
            val below = b.y >= a.y + a.height + spacing
            assertTrue("$what: tile $j is not after tile $i", rightOf || below)
        }
    }
}

/** An album that was not shrunk reaches one of its two budgets. */
internal fun checkBudgetTouched(
    layout: UiseAlbumLayout,
    options: UiseAlbumLayoutOptions,
    what: String = "",
) {
    assertTrue(
        "$what: ${layout.width}x${layout.height} touches neither budget",
        layout.width == options.maxWidth || layout.height == options.maxHeight,
    )
}

/** What holds in both modes. */
internal fun checkTiles(
    layout: UiseAlbumLayout,
    sizes: List<UiseAlbumSize>,
    options: UiseAlbumLayoutOptions,
    what: String = "",
) {
    assertEquals(what, sizes.size, layout.rects.size)
    checkGeometry(layout, options, what)
    checkGapless(layout, options.spacing, what)
    checkOrder(layout, options.spacing, what)
}
