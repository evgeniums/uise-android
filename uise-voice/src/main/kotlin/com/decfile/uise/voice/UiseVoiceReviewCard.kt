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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.components.UiseWaveformBar
import com.decfile.uise.components.UiseWaveformBarDefaults
import com.decfile.uise.theme.UiseTheme
import com.decfile.uise.R as UiseR

/**
 * The paused recording: its length, a button to listen to it, and its waveform with the handles that cut it. While it
 * plays the length reads "position / length". Shows nothing in other phases.
 */
@Composable
fun UiseVoiceReviewCard(
    state: UiseVoiceRecorderState,
    onEvent: (UiseVoiceRecorderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!state.reviewing) return
    val spacing = UiseTheme.spacing
    val colors = UiseTheme.colors
    val listening = state.phase == UiseVoiceRecorderPhase.Listening
    val duration = state.elapsedMs.coerceAtLeast(1).toFloat()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = UiseTheme.shapes.mediumShape,
        color = colors.surfaceContainer,
        contentColor = colors.onSurface,
    ) {
        Column(modifier = Modifier.padding(start = spacing.xs, end = spacing.md, top = spacing.sm)) {
            Row(
                modifier = Modifier.padding(start = spacing.md),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RecordDot(recording = false)
                ReviewTime(state)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        onEvent(
                            if (listening) {
                                UiseVoiceRecorderEvent.StopListening
                            } else {
                                UiseVoiceRecorderEvent.Listen
                            },
                        )
                    },
                    modifier = Modifier.size(UiseVoiceRecorderDefaults.ButtonSize),
                ) {
                    UiseIcon(
                        painterResource(
                            if (listening) UiseR.drawable.uise_ic_player_pause else UiseR.drawable.uise_ic_player_play,
                        ),
                        contentDescription =
                            stringResource(
                                if (listening) R.string.uise_voice_listen_pause else R.string.uise_voice_listen,
                            ),
                    )
                }
                UiseWaveformBar(
                    waveform = state.waveform,
                    progress = state.playbackMs / duration,
                    modifier = Modifier.weight(1f),
                    onSeekFinished = { onEvent(UiseVoiceRecorderEvent.Seek(it)) },
                    crop = state.crop,
                    minimumCrop = state.minimumCrop,
                    onCropChange = { onEvent(UiseVoiceRecorderEvent.Crop(it)) },
                    colors = UiseWaveformBarDefaults.colors(background = colors.surfaceContainer),
                    cropStateDescription = { VoiceTime.format((it * duration).toLong()) },
                )
            }
        }
    }
}

/** The kept length, or "position / length" while playing: two texts, so that the length does not move. */
@Composable
private fun ReviewTime(state: UiseVoiceRecorderState) {
    val listening = state.phase == UiseVoiceRecorderPhase.Listening
    val kept = VoiceTime.keptMillis(state)
    val position = VoiceTime.positionMillis(state)
    val keptText = VoiceTime.format(kept)
    val style = timeStyle()

    val keptSeconds = (kept / 1000).toInt()
    val length = pluralStringResource(R.plurals.uise_voice_seconds, keptSeconds, keptSeconds)
    val spoken =
        if (listening) {
            stringResource(R.string.uise_voice_position, (position / 1000).toInt(), length)
        } else {
            length
        }
    Row(modifier = Modifier.clearAndSetSemantics { contentDescription = spoken }) {
        if (listening) {
            // As wide as the length, which the position never passes.
            val measurer = rememberTextMeasurer()
            val pixels = remember(keptText, style, measurer) { measurer.measure(keptText, style).size.width }
            Text(
                text = VoiceTime.format(position),
                style = style,
                maxLines = 1,
                textAlign = TextAlign.End,
                modifier = Modifier.widthIn(min = with(LocalDensity.current) { pixels.toDp() }),
            )
        }
        Text(
            text = if (listening) stringResource(R.string.uise_voice_of_length, keptText) else keptText,
            style = style,
            maxLines = 1,
        )
    }
}
