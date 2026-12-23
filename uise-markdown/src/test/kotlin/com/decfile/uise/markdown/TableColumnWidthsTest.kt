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

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val READABLE = 400
private const val FIT = 200

class TableColumnWidthsTest {
    private fun widths(natural: IntArray, minimum: IntArray, available: Int) =
        tableColumnWidths(natural, minimum, READABLE, FIT, available)

    @Test
    fun aTableThatFitsKeepsItsWidths() {
        // Also a column wider than a readable one: there is room for it on one line.
        assertArrayEquals(intArrayOf(50, 900), widths(intArrayOf(50, 900), intArrayOf(20, 30), 950))
    }

    @Test
    fun aLongColumnWrapsToFillTheSpace() {
        val widths = widths(intArrayOf(60, 1000), intArrayOf(60, 80), 500)
        assertTrue(widths.contentToString(), widths[0] == 60 && widths[1] in 439..440)
    }

    @Test
    fun aTableThatDoesNotFitIsReadableAndScrolls() {
        assertArrayEquals(
            intArrayOf(150, 150, READABLE),
            widths(intArrayOf(150, 150, 1000), intArrayOf(150, 100, 80), 450),
        )
    }

    @Test
    fun manyShortColumnsAreNotSqueezed() {
        val natural = IntArray(7) { 100 }
        assertArrayEquals(natural, widths(natural, IntArray(7) { 40 }, 500))
    }

    @Test
    fun aLongWordKeepsItsColumnUpToTheReadableWidth() {
        // Its word of 300 is wider than a squeezed column, so the table scrolls.
        assertArrayEquals(intArrayOf(300, READABLE), widths(intArrayOf(300, 900), intArrayOf(300, 300), 450))
        assertArrayEquals(intArrayOf(READABLE), widths(intArrayOf(5000), intArrayOf(5000), 300))
    }

    @Test
    fun aReadableWidthBelowTheSqueezedOneWins() {
        assertArrayEquals(intArrayOf(90, 90), tableColumnWidths(intArrayOf(500, 500), intArrayOf(10, 10), 90, FIT, 120))
    }
}
