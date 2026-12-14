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

package com.decfile.uise.voice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.decfile.uise.components.UiseCropRange
import com.decfile.uise.theme.UiseTheme
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Held
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Listening
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Paused
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Pinned
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val Waveform: List<Int> =
    List(100) { i -> (30 + 200 * abs(sin(i * 0.37) * cos(i * 0.11))).toInt() + i * 53 % 29 }

/** The composer while recording: at rest, held, sliding each way, and locked. */
@Composable
internal fun UiseVoiceRecordingGallery() {
    Gallery {
        val held = UiseVoiceRecorderState(Held, elapsedMs = 3_400)
        Sample("Nothing recorded", UiseVoiceRecorderState())
        // The room above a held sample is for the lock.
        Sample("Held", held, room = 110.dp)
        Sample("Sliding to cancel", held, room = 110.dp, slide = UiseVoiceSlide(0.6f, 0f))
        Sample("Sliding to lock", held, room = 110.dp, slide = UiseVoiceSlide(0f, 0.8f))
        Sample("Locked", UiseVoiceRecorderState(Pinned, elapsedMs = 72_300))
    }
}

/** A paused recording and one that is playing. */
@Composable
internal fun UiseVoiceReviewGallery() {
    Gallery {
        val paused = UiseVoiceRecorderState(Paused, elapsedMs = 8_000, waveform = Waveform)
        Sample("Paused", paused)
        Sample("Cut at both ends", paused.copy(crop = UiseCropRange(0.2f, 0.7f)))
        Sample(
            "The smallest part, a long comment",
            paused.copy(
                crop = UiseCropRange(0.5f, 0.55f),
                comment = "The meeting moved to half past ten, in the small room on the second floor.",
            ),
        )
        Sample("Playing", paused.copy(phase = Listening, playbackMs = 3_100, crop = UiseCropRange(0.1f, 0.9f)))
    }
}

@Composable
private fun Gallery(content: @Composable () -> Unit) {
    Surface(color = UiseTheme.colors.surface) {
        Column(
            modifier = Modifier.padding(vertical = UiseTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm),
        ) {
            content()
        }
    }
}

@Composable
private fun Sample(
    title: String,
    state: UiseVoiceRecorderState,
    room: Dp = 0.dp,
    slide: UiseVoiceSlide = UiseVoiceSlide.None,
) {
    Column {
        Text(
            text = title,
            style = UiseTheme.typography.material.labelMedium,
            color = UiseTheme.colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = UiseTheme.spacing.lg),
        )
        Column(Modifier.padding(top = room)) {
            VoiceComposerLayout(
                state = state,
                onEvent = {},
                hasContent = false,
                onSendText = {},
                slide = slide,
            ) {
                SampleComposerField()
            }
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseVoiceRecordingGalleryPreview() {
    UiseTheme { UiseVoiceRecordingGallery() }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseVoiceReviewGalleryPreview() {
    UiseTheme { UiseVoiceReviewGallery() }
}
