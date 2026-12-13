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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.decfile.uise.components.UiseAlbum
import com.decfile.uise.components.UiseAlbumLayoutMode
import com.decfile.uise.components.UiseAlbumSize
import com.decfile.uise.theme.UiseTheme

/** Photographs of several shapes, a thumbnail and an image whose size is not known yet. */
private val sampleSizes =
    listOf(
        UiseAlbumSize(1600, 900),
        UiseAlbumSize(900, 1200),
        UiseAlbumSize(1200, 1200),
        UiseAlbumSize(1500, 1000),
        UiseAlbumSize(700, 1100),
        UiseAlbumSize(2000, 900),
        UiseAlbumSize(160, 120),
        UiseAlbumSize(1000, 1300),
        UiseAlbumSize.Unknown,
    )

@Composable
internal fun AlbumScreen() {
    var count by rememberSaveable { mutableFloatStateOf(4f) }
    var width by rememberSaveable { mutableFloatStateOf(300f) }
    var maxVisible by rememberSaveable { mutableFloatStateOf(10f) }
    var mode by rememberSaveable { mutableStateOf(UiseAlbumLayoutMode.Wide) }
    var thumbnailsOnly by rememberSaveable { mutableStateOf(false) }

    val sizes =
        List(count.toInt()) {
            if (thumbnailsOnly) UiseAlbumSize(120 + 15 * (it % 4), 100) else sampleSizes[it % sampleSizes.size]
        }
    CatalogScreen {
        Row(horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm)) {
            UiseAlbumLayoutMode.entries.forEach {
                FilterChip(selected = mode == it, onClick = { mode = it }, label = { Text(it.name) })
            }
        }
        SectionTitle("Images: ${count.toInt()}")
        Slider(value = count, onValueChange = { count = it }, valueRange = 1f..20f, steps = 18)
        SectionTitle("Shown at most: ${maxVisible.toInt()}")
        Slider(value = maxVisible, onValueChange = { maxVisible = it }, valueRange = 1f..20f, steps = 18)
        SectionTitle("Width: ${width.toInt()} dp")
        Slider(value = width, onValueChange = { width = it }, valueRange = 120f..360f)
        SwitchRow("Thumbnails only", thumbnailsOnly) { thumbnailsOnly = it }

        Box(modifier = Modifier.width(width.dp)) {
            UiseAlbum(sizes = sizes, mode = mode, maxVisible = maxVisible.toInt()) { index ->
                val colors = UiseTheme.colors
                Box(
                    modifier = Modifier.fillMaxSize().background(colors.avatarPalette[index % colors.avatarPalette.size]),
                    contentAlignment = Alignment.Center,
                ) {
                    val size = sizes[index]
                    Text(
                        text = if (size == UiseAlbumSize.Unknown) "${index + 1}: ?" else "${index + 1}: ${size.width}x${size.height}",
                        style = UiseTheme.typography.material.labelSmall,
                        color = colors.onAvatar,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
