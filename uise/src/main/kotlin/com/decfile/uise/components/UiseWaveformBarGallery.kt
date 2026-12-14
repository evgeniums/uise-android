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

/** A hundred values that look like speech, the same on every run. */
internal val SampleWaveform: List<Int> =
    List(100) { i -> (30 + 200 * abs(sin(i * 0.37) * cos(i * 0.11))).toInt() + i * 53 % 29 }

/** [UiseWaveformBar] in both styles, heard and unheard, cropped, without data and on a bubble. */
@Composable
internal fun UiseWaveformBarGallery() {
    Surface(color = UiseTheme.colors.surface) {
        Column(
            modifier = Modifier.padding(UiseTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(UiseTheme.spacing.xs),
        ) {
            val full = Modifier.fillMaxWidth()

            Label("Not played")
            UiseWaveformBar(SampleWaveform, 0f, full, onSeek = {})
            Label("Played to 40 %")
            UiseWaveformBar(SampleWaveform, 0.4f, full, onSeek = {})
            Label("No data yet")
            UiseWaveformBar(emptyList(), 0f, full)
            Label("Whole recording kept")
            UiseWaveformBar(SampleWaveform, 0f, full, onSeek = {}, crop = UiseCropRange.Full, onCropChange = {})
            Label("Cut at both ends, playing")
            UiseWaveformBar(
                SampleWaveform,
                0.45f,
                full,
                onSeek = {},
                crop = UiseCropRange(0.2f, 0.75f),
                onCropChange = {},
            )
            Label("Smallest crop, at each end")
            UiseWaveformBar(SampleWaveform, 0f, full, crop = UiseCropRange(0f, 0.05f), onCropChange = {})
            UiseWaveformBar(SampleWaveform, 0f, full, crop = UiseCropRange(0.95f, 1f), onCropChange = {})
            Label("Line, and line cut")
            UiseWaveformBar(emptyList(), 0.3f, full, style = UiseWaveformStyle.Line, onSeek = {})
            UiseWaveformBar(
                emptyList(),
                0.6f,
                full,
                style = UiseWaveformStyle.Line,
                onSeek = {},
                crop = UiseCropRange(0.25f, 0.8f),
                onCropChange = {},
            )
            Label("On a message bubble, not seekable")
            Surface(color = UiseTheme.colors.bubbleOutgoing, shape = UiseTheme.shapes.largeShape) {
                UiseWaveformBar(
                    SampleWaveform,
                    0.5f,
                    full.padding(UiseTheme.spacing.md),
                    colors =
                        UiseWaveformBarDefaults.colors(
                            heard = UiseTheme.colors.bubbleAccent,
                            background = UiseTheme.colors.bubbleOutgoing,
                        ),
                )
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = UiseTheme.typography.material.labelMedium, color = UiseTheme.colors.onSurfaceVariant)
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseWaveformBarGalleryPreview() {
    UiseTheme { UiseWaveformBarGallery() }
}
