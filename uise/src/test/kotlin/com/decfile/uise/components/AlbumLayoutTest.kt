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

/** The exact aspect mode: the cases of uise-desktop's tests. They assert invariants, not rectangles. */
class AlbumLayoutTest {
    private fun options(
        maxWidth: Int = 420,
        maxHeight: Int = 420,
        devicePixelRatio: Double = 1.0,
        shrinkFloor: Int = 0,
        spacing: Int = 2,
    ) = UiseAlbumLayoutOptions(
        maxWidth = maxWidth,
        maxHeight = maxHeight,
        devicePixelRatio = devicePixelRatio,
        shrinkFloor = shrinkFloor,
        spacing = spacing,
    )

    private fun layoutAndCheck(
        sizes: List<UiseAlbumSize>,
        options: UiseAlbumLayoutOptions = options(),
    ): UiseAlbumLayout {
        val layout = uiseAlbumLayout(sizes, options)
        val what = "$sizes in ${options.maxWidth}x${options.maxHeight}"
        checkTiles(layout, sizes, options, what)
        checkAspects(layout, sizes, what)
        return layout
    }

    private val realWorldMix =
        listOf(
            size(100, 100),
            size(2048, 2048),
            size(1599, 2048),
            size(100, 100),
            size(2048, 2048),
            size(442, 311),
            size(100, 100),
            size(473, 454),
        )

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

    private val thumbnails = listOf(size(60, 45), size(70, 50), size(55, 40), size(65, 48), size(60, 44))

    @Test
    fun noImages() {
        val layout = uiseAlbumLayout(emptyList())
        assertTrue(layout.rects.isEmpty())
        assertEquals(0, layout.width)
        assertEquals(0, layout.height)
    }

    @Test
    fun oneImage() {
        var layout = layoutAndCheck(listOf(size(1600, 900)))
        assertEquals(0, layout.rects[0].x)
        assertEquals(0, layout.rects[0].y)
        assertEquals(420, layout.rects[0].width)

        layout = layoutAndCheck(listOf(size(700, 1000)))
        assertEquals(420, layout.rects[0].height)
        assertTrue(layout.rects[0].width < 420)

        layout = layoutAndCheck(listOf(size(2000, 2000)))
        assertEquals(420, layout.rects[0].width)
        assertEquals(420, layout.rects[0].height)

        // An unknown size is a square, and there is nothing to shrink it to.
        layout = layoutAndCheck(listOf(UiseAlbumSize.Unknown))
        assertEquals(420, layout.rects[0].width)
        assertEquals(420, layout.rects[0].height)
    }

    @Test
    fun smallAlbums() {
        val albums =
            listOf(
                listOf(size(1600, 900), size(1600, 900)),
                listOf(size(1600, 900), size(700, 1000)),
                listOf(size(700, 1000), size(700, 1000)),
                listOf(size(700, 1000), size(700, 1000), size(1600, 900)),
                listOf(size(1000, 1000), size(1600, 900), size(1600, 900)),
                List(3) { size(1600, 1200) },
                listOf(size(2000, 600), size(700, 1000), size(1000, 1050)),
                listOf(size(1600, 900), size(600, 1200), size(1500, 850), size(650, 1250)),
                List(4) { size(1600, 1200) },
                List(4) { size(700, 1000) },
                listOf(size(1600, 900), size(600, 1200), size(1500, 850), size(650, 1250), size(1000, 1000)),
                listOf(
                    size(200, 200),
                    size(290, 380),
                    size(380, 290),
                    size(200, 380),
                    size(290, 200),
                    size(380, 200),
                    size(200, 290),
                ),
            )
        for (sizes in albums) {
            for (budget in listOf(320, 420, 590)) {
                val options = options(maxWidth = budget)
                val layout = layoutAndCheck(sizes, options)
                checkBudgetTouched(layout, options)
                layout.rects.forEach { assertTrue("$sizes at $budget", it.shortSide >= options.minTile) }
            }
        }
    }

    @Test
    fun twoLandscapesStack() {
        // Side by side they would be a low strip; stacked they are a little narrower and four times the area.
        val layout = layoutAndCheck(List(2) { size(1600, 900) })
        assertEquals(layout.rects[0].x, layout.rects[1].x)
        assertTrue(layout.rects[1].y > layout.rects[0].y)
        assertEquals(420, layout.height)
        assertTrue(layout.width < 420)
    }

    @Test
    fun sameInputSameResult() {
        assertEquals(uiseAlbumLayout(realWorldMix), uiseAlbumLayout(realWorldMix))
        layoutAndCheck(listOf(size(700, 1000), size(1000, 1050), size(2000, 600)))
    }

    @Test
    fun thumbnailsShrink() {
        var layout = layoutAndCheck(thumbnails)
        assertTrue(layout.width < 420)
        assertTrue(layout.height < 420)
        layout.rects.forEach { assertTrue(it.shortSide >= 59) }

        layout = layoutAndCheck(thumbnails, options(shrinkFloor = 100))
        assertTrue(layout.width < 420)
        layout.rects.forEach { assertTrue(it.shortSide >= 99) }

        // One photograph in the album and nothing shrinks.
        checkBudgetTouched(layoutAndCheck(thumbnails + size(1600, 900)), options())

        // A ratio of 0 switches the shrink off.
        val off = options(devicePixelRatio = 0.0)
        checkBudgetTouched(layoutAndCheck(thumbnails, off), off)
    }

    @Test
    fun oneSmallImageKeepsItsSize() {
        var layout = layoutAndCheck(listOf(size(100, 100)))
        assertEquals(100, layout.width)
        assertEquals(100, layout.height)

        layout = layoutAndCheck(listOf(size(200, 200)), options(devicePixelRatio = 2.0))
        assertEquals(100, layout.width)
        assertEquals(100, layout.height)

        // Under the floor it is held at the floor.
        layout = layoutAndCheck(listOf(size(30, 30)))
        assertEquals(60, layout.width)
        assertEquals(60, layout.height)
    }

    @Test
    fun thumbnailsGetTheSmallerTiles() {
        val sizes =
            listOf(size(100, 100), size(2048, 2048), size(100, 100), size(2048, 1365), size(100, 100), size(1600, 1200))
        for (ratio in listOf(1.0, 2.0)) {
            val options = options(devicePixelRatio = ratio)
            val layout = layoutAndCheck(sizes, options)
            checkBudgetTouched(layout, options)
            val areas = layout.rects.map { it.area }
            assertTrue(areas[0] + areas[2] + areas[4] < areas[1] + areas[3] + areas[5])
            assertTrue(areas.indexOf(areas.max()) in listOf(1, 3, 5))
        }
    }

    @Test
    fun heightIsNeverExceeded() {
        for (count in listOf(4, 10)) {
            val sizes = List(count) { size(700, 1000) }
            for ((width, height) in listOf(420 to 420, 200 to 1000, 1000 to 300)) {
                val options = options(maxWidth = width, maxHeight = height)
                checkBudgetTouched(layoutAndCheck(sizes, options), options)
            }
        }
    }

    @Test
    fun knownAndUnknownSizes() {
        val layout = layoutAndCheck(listOf(size(1600, 900), size(0, 0), size(700, 1000)))
        checkBudgetTouched(layout, options())
        assertTrue(abs(layout.rects[1].width - layout.rects[1].height) <= 1)
    }

    @Test
    fun aMixAcrossBudgets() {
        for (budget in listOf(320, 420, 590, 800)) {
            val options = options(maxWidth = budget, devicePixelRatio = 2.0)
            checkBudgetTouched(layoutAndCheck(realWorldMix, options), options)
        }
    }

    @Test
    fun placeholderBudgets() {
        val extent = 105
        val box = extent * 2 + 2

        var layout = layoutAndCheck(listOf(UiseAlbumSize.Unknown), options(maxWidth = extent, maxHeight = extent))
        assertEquals(extent, layout.width)
        assertEquals(extent, layout.height)

        layout = layoutAndCheck(List(2) { UiseAlbumSize.Unknown }, options(maxWidth = box, maxHeight = box))
        assertEquals(layout.rects[0].y, layout.rects[1].y)
        assertEquals(extent, layout.rects[0].width)
        assertEquals(extent, layout.rects[1].width)
        assertEquals(extent, layout.height)

        for (count in listOf(3, 4, 5)) {
            val options = options(maxWidth = box, maxHeight = box)
            layout = layoutAndCheck(List(count) { UiseAlbumSize.Unknown }, options)
            checkBudgetTouched(layout, options)
            layout.rects.forEach { assertTrue(it.shortSide >= options.minTile) }
        }
    }

    @Test
    fun randomAlbums() {
        val random = Random(20261003)
        val boxes = listOf(320 to 320, 420 to 420, 590 to 420, 200 to 600, 1000 to 300)
        val spacings = listOf(0, 2, 8)
        repeat(400) { iteration ->
            val sizes =
                List(random.nextInt(1, 13)) {
                    if (random.nextDouble() < 0.2) {
                        size(random.nextInt(30, 121), random.nextInt(30, 121))
                    } else {
                        val height = random.nextInt(600, 3001)
                        size(max(1, (height * random.nextDouble(0.3, 3.5)).toInt()), height)
                    }
                }
            val (width, height) = boxes[iteration % boxes.size]
            layoutAndCheck(
                sizes,
                options(
                    maxWidth = width,
                    maxHeight = height,
                    spacing = spacings[iteration % spacings.size],
                    devicePixelRatio = if (iteration % 2 == 0) 1.0 else 2.0,
                ),
            )
        }
    }

    @Test
    fun manyImages() {
        for (count in listOf(25, 60)) {
            layoutAndCheck(List(count) { tenMixed[it % tenMixed.size] })
        }
    }

    @Test
    fun aBudgetTooNarrowForTheFloor() {
        layoutAndCheck(listOf(size(1600, 900), size(700, 1000), size(1000, 1000)), options(maxWidth = 50))
    }
}
