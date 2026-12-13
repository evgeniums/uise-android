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

/**
 * The same rectangles as uise-desktop's album layout for the same input. The reference file is written by
 * `tools/album-reference/generate.sh` from the desktop sources.
 *
 * A few albums may differ by one unit at an edge. Where two split trees describe the same geometry, or an edge
 * falls half way between two units, the last bit of a floating-point result decides, and the desktop itself
 * gives different rectangles for them when built with and without fused multiply-add. Those are tens of images in
 * a budget of a few units each. A real difference in the algorithm moves far more albums than [MAX_ROUNDED].
 */
class AlbumDesktopReferenceTest {
    private class Case(
        val line: Int,
        val sizes: List<UiseAlbumSize>,
        val options: UiseAlbumLayoutOptions,
        val expected: UiseAlbumLayout,
    )

    private fun cases(): List<Case> {
        val stream = checkNotNull(javaClass.getResourceAsStream("/album-desktop-reference.txt"))
        return stream.bufferedReader().readLines().withIndex().filterNot { it.value.startsWith("#") }.map {
            parse(it.index + 1, it.value)
        }
    }

    private fun parse(
        number: Int,
        line: String,
    ): Case {
        val fields = line.split(';')
        val options =
            UiseAlbumLayoutOptions(
                mode = if (fields[0] == "wide") UiseAlbumLayoutMode.Wide else UiseAlbumLayoutMode.Presets,
                maxWidth = fields[1].toInt(),
                maxHeight = fields[2].toInt(),
                minTile = fields[3].toInt(),
                shrinkFloor = fields[4].toInt(),
                spacing = fields[5].toInt(),
                devicePixelRatio = fields[6].toDouble(),
            )
        val sizes = fields[7].split(' ').map { pair(it) }.map { (w, h) -> UiseAlbumSize(w, h) }
        val (width, height) = pair(fields[8])
        val rects =
            fields[9].split(' ').map { rect ->
                val (x, y, w, h) = rect.split(',').map { it.toInt() }
                UiseAlbumRect(x, y, w, h)
            }
        return Case(number, sizes, options, UiseAlbumLayout(rects, width, height))
    }

    private fun pair(text: String): List<Int> = text.split('x').map { it.toInt() }

    /** Whether every edge of every tile, and of the album, is within one unit. */
    private fun isWithinRounding(
        actual: UiseAlbumLayout,
        expected: UiseAlbumLayout,
    ): Boolean {
        fun near(
            a: Int,
            b: Int,
        ) = abs(a - b) <= 1
        return near(actual.width, expected.width) &&
            near(actual.height, expected.height) &&
            actual.rects.size == expected.rects.size &&
            actual.rects.zip(expected.rects).all { (a, e) ->
                near(a.x, e.x) && near(a.y, e.y) && near(a.x + a.width, e.x + e.width) &&
                    near(a.y + a.height, e.y + e.height)
            }
    }

    private fun describe(
        case: Case,
        actual: UiseAlbumLayout,
    ): String {
        val what = "line ${case.line} ${case.options.mode} ${case.sizes.size} images"
        val tile = case.expected.rects.indices.firstOrNull { case.expected.rects[it] != actual.rects[it] }
        return if (tile == null) {
            "$what: size ${actual.width}x${actual.height}, not ${case.expected.width}x${case.expected.height}"
        } else {
            "$what: tile $tile is ${actual.rects[tile]}, not ${case.expected.rects[tile]}"
        }
    }

    @Test
    fun sameRectanglesAsTheDesktop() {
        val cases = cases()
        assertTrue("only ${cases.size} cases", cases.size > 700)
        val different = ArrayList<String>()
        val rounded = ArrayList<String>()
        for (case in cases) {
            val actual = uiseAlbumLayout(case.sizes, case.options)
            if (actual == case.expected) continue
            val list = if (isWithinRounding(actual, case.expected)) rounded else different
            list.add(describe(case, actual))
        }
        assertEquals("${different.size} of ${cases.size} differ", "", different.take(10).joinToString("\n"))
        assertTrue("too many off by one:\n${rounded.take(10).joinToString("\n")}", rounded.size <= MAX_ROUNDED)
    }

    private companion object {
        const val MAX_ROUNDED = 5
    }
}
