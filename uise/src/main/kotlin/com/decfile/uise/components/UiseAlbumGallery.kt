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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseTheme

/** Sizes of photographs of several shapes, for the gallery and the catalog. */
internal val albumSampleSizes =
    listOf(
        UiseAlbumSize(1600, 900),
        UiseAlbumSize(900, 1200),
        UiseAlbumSize(1200, 1200),
        UiseAlbumSize(1500, 1000),
        UiseAlbumSize(700, 1100),
        UiseAlbumSize(2000, 900),
        UiseAlbumSize(1000, 1300),
    )

/** A stand-in for an image: a coloured fill with the number of the image, so that the order can be seen. */
@Composable
internal fun AlbumSampleTile(index: Int) {
    val colors = UiseTheme.colors
    Box(
        modifier = Modifier.fillMaxSize().background(colors.avatarPalette[index % colors.avatarPalette.size]),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = "${index + 1}", style = UiseTheme.typography.material.labelSmall, color = colors.onAvatar, maxLines = 1)
    }
}

private class GalleryAlbum(
    val mode: UiseAlbumLayoutMode,
    val sizes: List<UiseAlbumSize>,
    val shrinkFloor: Dp = UiseAlbumDefaultMinTile,
)

/**
 * Albums of 1, 3, 4 and 7 photographs in the exact aspect mode; 4 and 14 (10 shown, "+4") in the preset mode;
 * three images of unknown size; and five thumbnails, shown at their own small size as the floor allows it.
 */
@Composable
internal fun UiseAlbumGallery() {
    val spacing = UiseTheme.spacing
    val sample = { count: Int -> List(count) { albumSampleSizes[it % albumSampleSizes.size] } }
    val wide = UiseAlbumLayoutMode.Wide
    val presets = UiseAlbumLayoutMode.Presets
    val rows =
        listOf(
            GalleryAlbum(wide, sample(1)) to GalleryAlbum(wide, sample(3)),
            GalleryAlbum(wide, sample(4)) to GalleryAlbum(wide, sample(7)),
            GalleryAlbum(presets, sample(4).reversed()) to GalleryAlbum(presets, sample(14)),
            GalleryAlbum(wide, List(3) { UiseAlbumSize.Unknown }) to
                GalleryAlbum(wide, List(5) { UiseAlbumSize(90 + 15 * it, 90) }, shrinkFloor = 24.dp),
        )
    Surface(color = UiseTheme.colors.surface) {
        Column(modifier = Modifier.padding(spacing.lg), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            rows.forEach { (left, right) ->
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                    listOf(left, right).forEach { album ->
                        Box(modifier = Modifier.width(156.dp)) {
                            UiseAlbum(
                                sizes = album.sizes,
                                mode = album.mode,
                                maxHeight = 140.dp,
                                maxVisible = 10,
                                shrinkFloor = album.shrinkFloor,
                            ) { AlbumSampleTile(it) }
                        }
                    }
                }
            }
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseAlbumGalleryPreview() {
    UiseTheme { UiseAlbumGallery() }
}
