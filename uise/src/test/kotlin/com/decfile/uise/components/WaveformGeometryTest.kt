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

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveformGeometryTest {
    private val delta = 0.0001f

    private fun assertRange(
        start: Float,
        end: Float,
        range: UiseCropRange,
    ) {
        assertEquals("start of $range", start, range.start, delta)
        assertEquals("end of $range", end, range.end, delta)
    }

    @Test
    fun barsFillTheWidthButNeverOutnumberTheValues() {
        // Bars of 2 with 1 between them: 13 fit into 40, 66 into 200.
        assertEquals(13, WaveformGeometry.barCount(40f, 0f, 2f, 1f, 100))
        assertEquals(67, WaveformGeometry.barCount(200f, 0f, 2f, 1f, 100))
        assertEquals(100, WaveformGeometry.barCount(1000f, 0f, 2f, 1f, 100))
        // Without data there is nothing to limit them.
        assertEquals(333, WaveformGeometry.barCount(1000f, 0f, 2f, 1f, 0))
        // The handles take their room from the bars.
        assertEquals(10, WaveformGeometry.barCount(40f, 5f, 2f, 1f, 100))
        assertEquals(1, WaveformGeometry.barCount(0f, 0f, 2f, 1f, 100))
    }

    @Test
    fun mergedBarsKeepThePeaks() {
        val values = listOf(0, 255, 0, 0, 51, 0)
        assertArrayEquals(floatArrayOf(1f, 0f, 0.2f), WaveformGeometry.levels(values, 3), delta)
        assertArrayEquals(floatArrayOf(1f, 0.2f), WaveformGeometry.levels(values, 2), delta)
    }

    @Test
    fun aPeakSurvivesAnyNumberOfBars() {
        for (peakAt in 0 until 100) {
            val values = List(100) { if (it == peakAt) 255 else 0 }
            for (count in 1..100) {
                val levels = WaveformGeometry.levels(values, count)
                assertTrue("peak at $peakAt with $count bars", levels.any { it == 1f })
            }
        }
    }

    @Test
    fun levelsAreClampedAndEmptyIsFlat() {
        assertArrayEquals(floatArrayOf(1f, 0f), WaveformGeometry.levels(listOf(999, -5), 2), delta)
        assertArrayEquals(floatArrayOf(0f, 0f, 0f), WaveformGeometry.levels(emptyList(), 3), delta)
    }

    @Test
    fun fractionAndPositionAreInverse() {
        assertEquals(0.25f, WaveformGeometry.fractionAt(WaveformGeometry.xOf(0.25f, 200f, 4f), 200f, 4f), delta)
        assertEquals(0f, WaveformGeometry.fractionAt(1f, 200f, 4f), delta)
        assertEquals(1f, WaveformGeometry.fractionAt(199f, 200f, 4f), delta)
    }

    @Test
    fun aRangeThatIsTooNarrowIsWidenedWhereThereIsRoom() {
        assertRange(0.2f, 0.3f, WaveformGeometry.clampCrop(0.2f, 0.22f, 0.1f))
        assertRange(0.9f, 1f, WaveformGeometry.clampCrop(0.97f, 0.99f, 0.1f))
        assertRange(0f, 1f, WaveformGeometry.clampCrop(-1f, 2f, 0.1f))
        // The smallest crop is at most half.
        assertRange(0.1f, 0.6f, WaveformGeometry.clampCrop(0.1f, 0.2f, 0.9f))
    }

    @Test
    fun handlesDoNotCrossAndKeepTheSmallestCrop() {
        val range = UiseCropRange(0.2f, 0.6f)
        assertRange(0.5f, 0.6f, WaveformGeometry.moveHandle(range, CropHandle.Start, 0.9f, 0.1f))
        assertRange(0.2f, 0.3f, WaveformGeometry.moveHandle(range, CropHandle.End, 0f, 0.1f))
        assertRange(0f, 0.6f, WaveformGeometry.moveHandle(range, CropHandle.Start, -0.4f, 0.1f))
        assertRange(0.2f, 1f, WaveformGeometry.moveHandle(range, CropHandle.End, 1.4f, 0.1f))
    }

    @Test
    fun aTouchTakesTheNearerHandle() {
        // 200 wide with handles of 4 and targets of 48.
        fun at(
            x: Float,
            range: UiseCropRange,
        ) = WaveformGeometry.handleAt(x, range, 200f, 4f, 48f)

        assertEquals(CropHandle.Start, at(0f, UiseCropRange.Full))
        assertEquals(CropHandle.Start, at(47f, UiseCropRange.Full))
        assertNull(at(100f, UiseCropRange.Full))
        assertEquals(CropHandle.End, at(153f, UiseCropRange.Full))
        assertEquals(CropHandle.End, at(200f, UiseCropRange.Full))
        // Close together: the targets overlap and the nearer centre wins.
        val narrow = UiseCropRange(0.45f, 0.55f)
        assertEquals(CropHandle.Start, at(95f, narrow))
        assertEquals(CropHandle.End, at(105f, narrow))
    }

    @Test
    fun seekStaysInsideTheCrop() {
        val crop = UiseCropRange(0.2f, 0.6f)
        assertEquals(0.2f, WaveformGeometry.seekTarget(0.05f, crop), delta)
        assertEquals(0.6f, WaveformGeometry.seekTarget(0.9f, crop), delta)
        assertEquals(0.3f, WaveformGeometry.seekTarget(0.3f, crop), delta)
        assertEquals(0.9f, WaveformGeometry.seekTarget(0.9f, null), delta)
    }
}
