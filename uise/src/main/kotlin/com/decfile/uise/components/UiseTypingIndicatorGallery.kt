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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseTheme

/** The bump at four moments of a cycle, in both colours, a short and a long text, and the cut after two lines. */
@Composable
internal fun UiseTypingIndicatorGallery() {
    val spacing = UiseTheme.spacing
    val colors = UiseTheme.colors
    val type = UiseTheme.typography.material
    Surface(color = colors.surface) {
        Column(modifier = Modifier.padding(spacing.lg), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            listOf(0f, 0.25f, 0.5f, 0.75f).forEach { phase ->
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                    UiseTypingIndicator("Anna is typing", type.bodyMedium.directedByContent(), colors.primary, phase = phase)
                    Text("phase $phase", style = type.labelMedium, color = colors.onSurfaceVariant)
                }
            }
            UiseTypingIndicator("typing", type.bodySmall, colors.onSurfaceVariant, phase = 0.5f)
            UiseTypingIndicator(
                "Alexandra Longname, Bob and 3 other members are typing a very long message to everybody",
                type.bodyMedium.directedByContent(),
                colors.primary,
                modifier = Modifier.width(240.dp),
                minLines = 2,
                maxLines = 2,
                phase = 0.5f,
            )
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseTypingIndicatorGalleryPreview() {
    UiseTheme { UiseTypingIndicatorGallery() }
}
