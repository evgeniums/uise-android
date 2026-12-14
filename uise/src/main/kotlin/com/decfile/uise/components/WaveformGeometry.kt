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

/** Which of the two crop handles of [UiseWaveformBar]. */
internal enum class CropHandle { Start, End }

/**
 * The arithmetic of [UiseWaveformBar], after the desktop's `WaveformBar`.
 *
 * Positions along the bar are *logical*: they grow with time, whatever the layout direction. Right to left is a mirror
 * applied to the touch and to the drawing, not to the numbers. `margin` is the room the crop handles need at each end,
 * since they sit outside the range they enclose; it is zero without them.
 */
internal object WaveformGeometry {
    const val MAX_LEVEL = 255
    const val MAX_MINIMUM_CROP = 0.5f

    /** The number of bars that fit, never more than one per value. An empty waveform fills the width. */
    fun barCount(
        width: Float,
        margin: Float,
        barWidth: Float,
        spacing: Float,
        values: Int,
    ): Int {
        val inner = (width - 2 * margin).coerceAtLeast(0f)
        val fit = ((inner + spacing) / (barWidth + spacing)).toInt().coerceAtLeast(1)
        return if (values == 0) fit else minOf(fit, values)
    }

    /**
     * The height of each of [count] bars as 0..1. A bar that stands for several values takes the largest, so a narrow
     * bar keeps the peaks of the shape. Values out of 0..255 are clamped.
     */
    fun levels(
        values: List<Int>,
        count: Int,
    ): FloatArray =
        FloatArray(count) { i ->
            if (values.isEmpty()) return@FloatArray 0f
            val begin = (i.toLong() * values.size / count).toInt()
            val end = ((i + 1L) * values.size / count).toInt().coerceAtLeast(begin + 1)
            var peak = 0
            for (j in begin until minOf(end, values.size)) peak = maxOf(peak, values[j])
            peak.coerceAtMost(MAX_LEVEL) / MAX_LEVEL.toFloat()
        }

    fun xOf(
        fraction: Float,
        width: Float,
        margin: Float,
    ): Float = margin + (width - 2 * margin).coerceAtLeast(1f) * fraction

    fun fractionAt(
        x: Float,
        width: Float,
        margin: Float,
    ): Float = ((x - margin) / (width - 2 * margin).coerceAtLeast(1f)).coerceIn(0f, 1f)

    /** [start]..[end] inside 0..1 and at least [minimum] wide, moving whichever end has room. */
    fun clampCrop(
        start: Float,
        end: Float,
        minimum: Float,
    ): UiseCropRange {
        val min = minimum.coerceIn(0f, MAX_MINIMUM_CROP)
        val from = start.coerceIn(0f, 1f)
        val to = end.coerceIn(0f, 1f)
        return when {
            to - from >= min -> UiseCropRange(from, to)
            from + min <= 1f -> UiseCropRange(from, from + min)
            else -> UiseCropRange(1f - min, 1f)
        }
    }

    /** [range] with one handle dragged to [edge]. The handles cannot cross and keep [minimum] between them. */
    fun moveHandle(
        range: UiseCropRange,
        handle: CropHandle,
        edge: Float,
        minimum: Float,
    ): UiseCropRange {
        val min = minimum.coerceIn(0f, MAX_MINIMUM_CROP)
        return when (handle) {
            CropHandle.Start -> range.copy(start = minOf(edge, range.end - min).coerceAtLeast(0f))
            CropHandle.End -> range.copy(end = maxOf(edge, range.start + min).coerceAtMost(1f))
        }
    }

    /**
     * The handle a touch at [x] takes, or null. Each handle has a target [touch] wide around it, pushed inside the bar
     * when the handle is at an end. Where both targets reach, the nearer handle wins.
     */
    fun handleAt(
        x: Float,
        range: UiseCropRange,
        width: Float,
        margin: Float,
        touch: Float,
    ): CropHandle? {
        val startCenter = xOf(range.start, width, margin) - margin / 2
        val endCenter = xOf(range.end, width, margin) + margin / 2

        fun hits(center: Float): Boolean {
            val half = touch / 2
            val zone = if (width > touch) center.coerceIn(half, width - half) else width / 2
            return abs(x - zone) <= half
        }

        val onStart = hits(startCenter)
        val onEnd = hits(endCenter)
        return when {
            onStart && onEnd -> if (abs(x - startCenter) <= abs(x - endCenter)) CropHandle.Start else CropHandle.End
            onStart -> CropHandle.Start
            onEnd -> CropHandle.End
            else -> null
        }
    }

    /** Where a seek to [fraction] lands: inside the crop range when there is one. */
    fun seekTarget(
        fraction: Float,
        crop: UiseCropRange?,
    ): Float = if (crop == null) fraction.coerceIn(0f, 1f) else fraction.coerceIn(crop.start, maxOf(crop.start, crop.end))
}
