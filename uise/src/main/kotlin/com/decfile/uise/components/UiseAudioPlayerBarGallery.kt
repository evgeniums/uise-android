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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.decfile.uise.theme.UiseTheme
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal val SampleWaveform = List(100) { (20 + 235 * abs(sin(it * 0.35) * cos(it * 0.115))).toInt() }

/** [UiseAudioPlayerBar] under a header, playing a recording and a file, in each of its states. */
@Composable
internal fun UiseAudioPlayerBarGallery() {
    val voice =
        UiseAudioPlayerState(
            title = "Maria Keller",
            titleTail = "Today, 14:32",
            playing = true,
            positionMs = 5_000,
            durationMs = 12_000,
            waveform = SampleWaveform,
            speed = 1.5f,
        )
    Surface(color = UiseTheme.colors.surface) {
        Column(verticalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm)) {
            Text(
                "Maria Keller",
                Modifier.fillMaxWidth().padding(UiseTheme.spacing.lg),
                style = UiseTheme.typography.material.titleLarge,
            )
            UiseAudioPlayerBar(voice, onEvent = {})
            UiseAudioPlayerBar(voice.copy(playing = false, speed = 1f), onEvent = {})
            UiseAudioPlayerBar(
                voice.copy(
                    title = "Alexandra Konstantinopolskaya-Vishnevetskaya",
                    titleTail = "Yesterday, 09:15",
                    earpiece = true,
                    speed = 0.75f,
                ),
                onEvent = {},
            )
            UiseAudioPlayerBar(
                voice.copy(playing = false, positionMs = 0, loading = true, loadProgress = 0.4f),
                onEvent = {},
            )
            UiseAudioPlayerBar(
                UiseAudioPlayerState(
                    title = "interview-with-the-whole-team-final-version-2.mp3",
                    titleMiddleEllipsis = true,
                    playing = true,
                    positionMs = 42_000,
                    durationMs = 3_725_000,
                ),
                onEvent = {},
            )
            UiseAudioPlayerBar(
                UiseAudioPlayerState(title = "stream.ogg", titleClickable = false, positionMs = 3_000),
                onEvent = {},
            )
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseAudioPlayerBarGalleryPreview() {
    UiseTheme { UiseAudioPlayerBarGallery() }
}
