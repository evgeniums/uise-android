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

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.decfile.uise.R
import java.util.Locale

/** The times of a player. Digits and colons only, so they read the same in every language. */
object UiseAudioTime {
    /** [ms] as "m:ss", or "h:mm:ss" from one hour up. A negative time shows as zero. */
    fun format(ms: Long): String {
        val total = ms.coerceAtLeast(0) / 1000
        val seconds = total % 60
        val minutes = total / 60 % 60
        val hours = total / 3600
        return if (hours > 0) {
            String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
        }
    }

    /**
     * [text] with every digit replaced by the widest one, by [measure]. No time of the same shape is wider, so a
     * label that keeps this much room never moves what follows it.
     */
    fun widestMask(
        text: String,
        measure: (Char) -> Float,
    ): String {
        val widest = ('0'..'9').maxBy(measure)
        return String(CharArray(text.length) { if (text[it] in '0'..'9') widest else text[it] })
    }
}

/** [style] with digits of one width, where the font has them. */
internal fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

/** For numbers with signs, which a right-to-left line would reorder. */
internal fun TextStyle.leftToRight(): TextStyle = copy(textDirection = TextDirection.Ltr)

/** The width to keep for a time that goes no further than [longest]. */
@Composable
internal fun rememberTimeWidth(
    longest: String,
    style: TextStyle,
): Dp {
    val measurer: TextMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(longest, style, density, measurer) {
        val mask = UiseAudioTime.widestMask(longest) { measurer.measure(it.toString(), style).size.width.toFloat() }
        with(density) { measurer.measure(mask, style).size.width.toDp() }
    }
}

/**
 * "position / duration", where the position keeps the width of [longest], so that the rest does not move as it ticks.
 * It reads left to right in every language.
 */
@Composable
fun UiseAudioClock(
    position: String,
    duration: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    longest: String = duration,
) {
    val tabular = style.tabular()
    val width = rememberTimeWidth(longest, tabular)
    val suffix = stringResource(R.string.uise_audio_clock_duration, duration)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier = modifier) {
            Text(position, Modifier.widthIn(min = width), style = tabular, color = color, maxLines = 1)
            Text(suffix, style = tabular, color = color, maxLines = 1)
        }
    }
}
