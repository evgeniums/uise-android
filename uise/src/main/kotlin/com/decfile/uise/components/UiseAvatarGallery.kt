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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseTheme

/**
 * Every state of [UiseAvatar] on one surface. It is what the previews and the screenshot tests show,
 * so a change to the component is reviewed against all of its states at once.
 */
@Composable
internal fun UiseAvatarGallery() {
    val spacing = UiseTheme.spacing
    Surface(color = UiseTheme.colors.surface) {
        Column(
            modifier = Modifier.padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            GalleryRow("Sizes") {
                listOf(24, 40, 56, 72).forEach { UiseAvatar(name = "Anna Petrova", size = it.dp) }
            }
            GalleryRow("Names") {
                UiseAvatar(name = "Bob")
                UiseAvatar(name = "Chen Wei Ling")
                UiseAvatar(name = "  ")
                UiseAvatar(name = "😀 Emoji")
                UiseAvatar(name = "Дмитрий Иванов")
            }
            GalleryRow("Status") {
                UiseAvatarStatus.entries.forEach { UiseAvatar(name = "Anna Petrova", size = 48.dp, status = it) }
            }
            GalleryRow("Image") {
                UiseAvatar(name = "Anna Petrova", size = 48.dp, image = ColorPainter(Color(0xFF6C7689)))
                UiseAvatar(
                    name = "Anna Petrova",
                    size = 48.dp,
                    image = ColorPainter(Color(0xFF6C7689)),
                    status = UiseAvatarStatus.Online,
                )
            }
        }
    }
}

@Composable
private fun GalleryRow(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm)) {
        Text(text = title, style = UiseTheme.typography.material.labelMedium, color = UiseTheme.colors.onSurfaceVariant)
        Row(
            horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content()
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun UiseAvatarGalleryPreview() {
    UiseTheme { UiseAvatarGallery() }
}
