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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.decfile.uise.R
import com.decfile.uise.theme.UiseTheme

private const val ICONS_PER_ROW = 4

/** Every icon with its name, and the tint in a few colours. */
@Composable
internal fun UiseIconGallery() {
    val spacing = UiseTheme.spacing
    val colors = UiseTheme.colors
    Surface(color = colors.surface) {
        Column(modifier = Modifier.padding(spacing.lg), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.lg)) {
                listOf(colors.onSurface, colors.primary, colors.error).forEach {
                    UiseIcon(R.drawable.uise_ic_bell, contentDescription = null, tint = it)
                }
                UiseIcon(R.drawable.uise_ic_bell, contentDescription = null, size = spacing.xxl)
            }
            uiseIconEntries.chunked(ICONS_PER_ROW).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    row.forEach { entry ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            UiseIcon(entry.id, contentDescription = null)
                            Text(
                                text = if (entry.filled) "${entry.name} (filled)" else entry.name,
                                style = UiseTheme.typography.material.labelSmall,
                                color = colors.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    repeat(ICONS_PER_ROW - row.size) { Column(modifier = Modifier.weight(1f)) {} }
                }
            }
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseIconGalleryPreview() {
    UiseTheme { UiseIconGallery() }
}
