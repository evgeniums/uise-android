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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseTheme

/** [UiseVoiceEndButton] beside a sample composer field, in each of its looks. */
@Composable
internal fun UiseVoiceEndButtonGallery() {
    Surface(color = UiseTheme.colors.surface) {
        Column(
            modifier = Modifier.padding(vertical = UiseTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm),
        ) {
            Sample("Nothing typed")
            Sample("Something typed", text = "See you at ten", hasContent = true)
            Sample("Held", state = UiseVoiceRecorderState(UiseVoiceRecorderPhase.Held))
            Sample("Locked: sends the recording", state = UiseVoiceRecorderState(UiseVoiceRecorderPhase.Pinned))
            Sample("Recording not allowed now", voiceEnabled = false)
            Sample("No voice messages here", voiceAvailable = false)
            Sample(
                "After a recording that was too short",
                state = UiseVoiceRecorderState(tooShort = true),
                // Room for the hint above the button.
                modifier = Modifier.padding(top = 96.dp),
            )
        }
    }
}

@Composable
private fun Sample(
    title: String,
    modifier: Modifier = Modifier,
    state: UiseVoiceRecorderState = UiseVoiceRecorderState(),
    text: String? = null,
    hasContent: Boolean = false,
    voiceAvailable: Boolean = true,
    voiceEnabled: Boolean = true,
) {
    val colors = UiseTheme.colors
    val spacing = UiseTheme.spacing
    Column {
        Text(
            text = title,
            style = UiseTheme.typography.material.labelMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.xs),
        )
        Row(
            modifier = modifier.fillMaxWidth().padding(horizontal = spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            verticalAlignment = Alignment.Bottom,
        ) {
            SampleComposerField(text)
            UiseVoiceEndButton(
                state = state,
                onEvent = {},
                hasContent = hasContent,
                onSendText = {},
                voiceAvailable = voiceAvailable,
                voiceEnabled = voiceEnabled,
            )
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseVoiceEndButtonGalleryPreview() {
    UiseTheme { UiseVoiceEndButtonGallery() }
}
