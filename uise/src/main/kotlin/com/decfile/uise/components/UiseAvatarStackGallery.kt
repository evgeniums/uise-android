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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.decfile.uise.theme.UiseTheme

/** [UiseAvatarStack] with no, one, three and more avatars, and with a small and a large count. */
@Composable
internal fun UiseAvatarStackGallery() {
    val spacing = UiseTheme.spacing
    Surface(color = UiseTheme.colors.surface) {
        Column(modifier = Modifier.padding(spacing.lg), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            StackRow("One", names = listOf("Anna"), count = 2)
            StackRow("Three", names = listOf("Anna", "Bob", "Chen"), count = 5)
            StackRow("Five, many", names = listOf("Anna", "Bob", "Chen", "Dina", "Egor"), count = 250)
            StackRow("No count", names = listOf("Anna", "Bob"), count = 0)
            StackRow("Count only", names = emptyList(), count = 7)
        }
    }
}

@Composable
private fun StackRow(title: String, names: List<String>, count: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UiseAvatarStack(
            avatars = names.map { name -> { UiseAvatar(name = name, size = UiseAvatarStackDefaults.AvatarSize) } },
            count = count,
            contentDescription = title,
            onClick = {},
        )
        Text(
            text = title,
            style = UiseTheme.typography.material.labelMedium,
            color = UiseTheme.colors.onSurfaceVariant,
        )
    }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseAvatarStackGalleryPreview() {
    UiseTheme { UiseAvatarStackGallery() }
}
