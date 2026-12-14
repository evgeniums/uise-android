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

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.decfile.uise.components.UiseAudioPlayerBar
import com.decfile.uise.components.UiseAudioPlayerEvent
import com.decfile.uise.components.UiseAudioPlayerState
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin

private const val TICK_MS = 100L
private const val DURATION_MS = 42_000L

private val Waveform = List(100) { (30 + 225 * abs(sin(it * 0.27))).toInt() }

/** A pretend player: the position ticks, at the chosen speed. Nothing sounds. */
@Composable
internal fun AudioPlayerScreen() {
    var open by rememberSaveable { mutableStateOf(true) }
    var playing by rememberSaveable { mutableStateOf(false) }
    var position by rememberSaveable { mutableLongStateOf(0L) }
    var speed by rememberSaveable { mutableFloatStateOf(1f) }
    var file by rememberSaveable { mutableStateOf(false) }
    var earpiece by rememberSaveable { mutableStateOf(false) }
    var jumps by rememberSaveable { mutableStateOf(0) }
    LaunchedEffect(playing) {
        while (playing) {
            delay(TICK_MS)
            position += (TICK_MS * speed).toLong()
            if (position >= DURATION_MS) {
                position = 0
                playing = false
            }
        }
    }

    CatalogScreen {
        if (open) {
            UiseAudioPlayerBar(
                state =
                    UiseAudioPlayerState(
                        title = if (file) "interview-with-the-whole-team.mp3" else "Maria Keller",
                        titleTail = if (file) null else "Today, 14:32",
                        titleMiddleEllipsis = file,
                        playing = playing,
                        positionMs = position,
                        durationMs = DURATION_MS,
                        waveform = if (file) null else Waveform,
                        speed = speed,
                        earpiece = earpiece,
                    ),
                onEvent = { event ->
                    when (event) {
                        UiseAudioPlayerEvent.Play -> playing = true
                        UiseAudioPlayerEvent.Pause -> playing = false
                        is UiseAudioPlayerEvent.Seek -> position = event.positionMs
                        is UiseAudioPlayerEvent.Speed -> speed = event.speed
                        UiseAudioPlayerEvent.Close -> {
                            open = false
                            playing = false
                            position = 0
                        }
                        UiseAudioPlayerEvent.TitleClick -> jumps++
                    }
                },
            )
        } else {
            Button(onClick = { open = true }) { Text("Open the player") }
        }
        Text("Title tapped $jumps times")
        SwitchRow("A file", file) { file = it }
        SwitchRow("Earpiece", earpiece) { earpiece = it }
    }
}
