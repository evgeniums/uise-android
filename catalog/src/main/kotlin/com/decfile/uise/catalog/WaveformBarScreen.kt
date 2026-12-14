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

package com.decfile.uise.catalog

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.decfile.uise.components.UiseCropRange
import com.decfile.uise.components.UiseWaveformBar
import com.decfile.uise.components.UiseWaveformStyle
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val Waveform: List<Int> =
    List(100) { i -> (30 + 200 * abs(sin(i * 0.37) * cos(i * 0.11))).toInt() + i * 53 % 29 }

@Composable
internal fun WaveformBarScreen() {
    var progress by rememberSaveable { mutableFloatStateOf(0f) }
    var start by rememberSaveable { mutableFloatStateOf(0f) }
    var end by rememberSaveable { mutableFloatStateOf(1f) }
    var playing by rememberSaveable { mutableStateOf(false) }
    var line by rememberSaveable { mutableStateOf(false) }
    var croppable by rememberSaveable { mutableStateOf(true) }
    var noData by rememberSaveable { mutableStateOf(false) }
    var lastSeek by rememberSaveable { mutableStateOf("—") }

    val kept = if (croppable) UiseCropRange(start, end) else UiseCropRange.Full
    LaunchedEffect(playing, kept) {
        while (playing) {
            delay(50)
            progress = if (progress >= kept.end || progress < kept.start) kept.start else progress + 0.004f
        }
    }

    CatalogScreen {
        UiseWaveformBar(
            waveform = if (noData) emptyList() else Waveform,
            progress = progress,
            modifier = Modifier.fillMaxWidth(),
            style = if (line) UiseWaveformStyle.Line else UiseWaveformStyle.Bars,
            onSeek = { progress = it },
            onSeekFinished = { lastSeek = percent(it) },
            crop = if (croppable) kept else null,
            onCropChange = {
                start = it.start
                end = it.end
            },
        )
        Text("Position ${percent(progress)}, last seek $lastSeek")
        Text("Kept ${percent(kept.start)} to ${percent(kept.end)}")
        SwitchRow("Playing", playing) { playing = it }
        SwitchRow("Line style", line) { line = it }
        SwitchRow("Crop handles", croppable) { croppable = it }
        SwitchRow("No data", noData) { noData = it }
    }
}

private fun percent(fraction: Float) = String.format(Locale.getDefault(), "%.0f %%", fraction * 100)
