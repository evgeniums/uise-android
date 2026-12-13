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
import org.junit.Test
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

/** The preset mode: the cases of uise-desktop's tests. It crops, so aspects are not checked. */
class AlbumPresetsTest {
    private val base = UiseAlbumLayoutOptions(mode = UiseAlbumLayoutMode.Presets)

    /** A block of two or more images spans the whole width, unless it was shrunk. */
    private fun layoutAndCheck(
        sizes: List<UiseAlbumSize>,
        options: UiseAlbumLayoutOptions = base,
        fullWidth: Boolean = true,
    ): UiseAlbumLayout {
        val layout = uiseAlbumLayout(sizes, options)
        val what = "$sizes in ${options.maxWidth}x${options.maxHeight}"
        checkTiles(layout, sizes, options, what)
        if (fullWidth && sizes.size > 1) assertEquals(what, options.maxWidth, layout.width)
        return layout
    }

    private fun rowsOf(layout: UiseAlbumLayout) = layout.rects.map { it.y }.distinct().size

    private val thumbnails = listOf(size(60, 45), size(70, 50), size(55, 40), size(65, 48), size(60, 44))

    private val tenMixed =
        listOf(
            size(1600, 900),
            size(600, 1200),
            size(1500, 850),
            size(650, 1250),
            size(1000, 1000),
            size(1200, 800),
            size(800, 1200),
            size(1600, 900),
            size(900, 900),
            size(1400, 1000),
        )

    @Test
    fun oneImage() {
        // Full width, the height from the clamped ratio (1.7 here, the image has 1.78).
        var layout = layoutAndCheck(listOf(size(1600, 900)))
        assertEquals(420, layout.rects[0].width)
        assertEquals(420 * 1000 / 1700, layout.rects[0].height)

        layout = layoutAndCheck(listOf(size(700, 1000)))
        assertEquals(420, layout.rects[0].height)
        assertTrue(layout.rects[0].width < 420)

        assertTrue(uiseAlbumLayout(emptyList(), base).rects.isEmpty())
    }

    @Test
    fun twoSimilarLandscapesStack() {
        val layout = layoutAndCheck(List(2) { size(1600, 900) })
        assertEquals(420, layout.rects[0].width)
        assertEquals(420, layout.rects[1].width)
        assertTrue(layout.rects[1].y > layout.rects[0].y)
        assertEquals(420, layout.height)
    }

    @Test
    fun twoSimilarPortraitsTakeHalfEach() {
        val (a, b) = layoutAndCheck(listOf(size(700, 1000), size(720, 1000))).rects
        assertEquals(a.y, b.y)
        assertTrue(abs(a.width - b.width) <= 1)
    }

    @Test
    fun threeNarrowImagesMakeARow() {
        assertEquals(1, rowsOf(layoutAndCheck(List(3) { size(700, 1000) })))
    }

    @Test
    fun aWideFirstOfFourGoesOnTop() {
        val rects =
            layoutAndCheck(listOf(size(1600, 900), size(1000, 1000), size(700, 1000), size(1200, 800))).rects
        assertEquals(420, rects[0].width)
        assertEquals(rects[1].y, rects[2].y)
        assertEquals(rects[2].y, rects[3].y)
        assertTrue(rects[1].y > rects[0].y)
    }

    @Test
    fun aNarrowFirstOfFourIsAColumn() {
        val layout =
            layoutAndCheck(listOf(size(700, 1000), size(1600, 900), size(1000, 1000), size(1600, 900)))
        val rects = layout.rects
        assertEquals(layout.height, rects[0].height)
        assertEquals(rects[1].x, rects[2].x)
        assertEquals(rects[2].x, rects[3].x)
        assertTrue(rects[1].y < rects[2].y && rects[2].y < rects[3].y)
    }

    @Test
    fun aSquareFirstOfFourMakesAGrid() {
        val rects =
            layoutAndCheck(listOf(size(1000, 1000), size(1600, 900), size(600, 1200), size(1500, 850))).rects
        assertEquals(rects[0].x, rects[2].x)
        assertEquals(rects[1].x, rects[3].x)
        assertEquals(rects[0].width, rects[2].width)
        assertEquals(rects[0].y, rects[1].y)
        assertEquals(rects[2].y, rects[3].y)
    }

    @Test
    fun sevenSquaresAreThreeAndFour() {
        // The tie with four and three goes to the lexicographically smaller composition.
        val rects = layoutAndCheck(List(7) { size(1000, 1000) }).rects
        assertEquals(rects[0].y, rects[2].y)
        assertTrue(rects[3].y > rects[2].y)
        assertEquals(rects[3].y, rects[6].y)
    }

    @Test
    fun manyImages() {
        layoutAndCheck(List(10) { size(700, 1000) })
        // More than the rows of the search can hold.
        layoutAndCheck(List(25) { tenMixed[it % tenMixed.size] })
        assertEquals(uiseAlbumLayout(tenMixed, base), uiseAlbumLayout(tenMixed, base))
    }

    @Test
    fun thumbnailsShrink() {
        val alone = layoutAndCheck(listOf(size(100, 100)), fullWidth = false)
        assertTrue(alone.width <= 100)
        assertTrue(alone.width >= base.minTile)

        val options = base.copy(shrinkFloor = 100)
        val layout = layoutAndCheck(thumbnails, options, fullWidth = false)
        assertTrue(layout.width < 420)
        layout.rects.forEach { assertTrue(it.shortSide >= 99) }

        layoutAndCheck(thumbnails + size(1600, 900), options)
    }

    @Test
    fun oneSmallImageKeepsItsAspect() {
        val options = base.copy(devicePixelRatio = 2.0, shrinkFloor = 60)

        // 198x89 logical, outside the 1.7 clamp: shown as it is, neither cropped nor enlarged.
        val screenshot = listOf(size(396, 178))
        var layout = layoutAndCheck(screenshot, options, fullWidth = false)
        checkAspects(layout, screenshot)
        assertTrue(abs(layout.width - 198) <= 1)
        assertTrue(abs(layout.height - 89) <= 1)

        val tiny = listOf(size(40, 20))
        layout = layoutAndCheck(tiny, options, fullWidth = false)
        checkAspects(layout, tiny)
        assertTrue(layout.rects[0].shortSide >= 59)

        // Too large for the budget at natural size: the clamp applies.
        layout = layoutAndCheck(listOf(size(4000, 1000)), options)
        assertEquals(420, layout.width)
        assertEquals(420 * 1000 / 1700, layout.height)

        // An unknown size is not a small image.
        layoutAndCheck(listOf(UiseAlbumSize.Unknown), options, fullWidth = false)
    }

    @Test
    fun randomAlbums() {
        val random = Random(20261003)
        val boxes = listOf(320 to 320, 420 to 420, 590 to 420, 200 to 600, 1000 to 300, 50 to 420)
        val spacings = listOf(0, 2, 8)
        repeat(400) { iteration ->
            val sizes =
                List(random.nextInt(1, 13)) {
                    if (random.nextDouble() < 0.2) {
                        size(random.nextInt(30, 121), random.nextInt(30, 121))
                    } else {
                        val height = random.nextInt(600, 3001)
                        size(max(1, (height * random.nextDouble(0.25, 4.0)).toInt()), height)
                    }
                }
            val (width, height) = boxes[iteration % boxes.size]
            val options =
                base.copy(
                    maxWidth = width,
                    maxHeight = height,
                    spacing = spacings[iteration % spacings.size],
                    devicePixelRatio = if (iteration % 2 == 0) 1.0 else 2.0,
                )
            // An album of thumbnails may be shrunk, so the width is not asserted.
            layoutAndCheck(sizes, options, fullWidth = false)
        }
    }
}
