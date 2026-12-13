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

class TableColumnWidthsTest {
    @Test
    fun aTableThatFitsKeepsItsWidths() {
        assertArrayEquals(intArrayOf(50, 100), tableColumnWidths(intArrayOf(50, 100), intArrayOf(20, 30), 200))
    }

    @Test
    fun aTableThatCannotFitTakesItsLongestWords() {
        assertArrayEquals(intArrayOf(20, 30), tableColumnWidths(intArrayOf(50, 100), intArrayOf(20, 30), 40))
    }

    @Test
    fun columnsShrinkTowardsTheirLongestWord() {
        val widths = tableColumnWidths(intArrayOf(40, 40, 300), intArrayOf(40, 30, 60), 200)
        assertTrue(widths.sum() <= 200 && widths.sum() >= 198)
        assertTrue(widths[0] == 40 && widths[1] in 30..40 && widths[2] in 60..300)
        // The long column gives up the most.
        assertTrue(300 - widths[2] > 40 - widths[1])
    }
}
