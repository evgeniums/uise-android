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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.decfile.uise.R
import com.decfile.uise.theme.UiseTheme
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** How tall an album may be when nothing smaller is asked for. */
val UiseAlbumDefaultMaxHeight: Dp = 420.dp

/** The short side a tile is kept above. */
val UiseAlbumDefaultMinTile: Dp = 60.dp

/** How dark the last tile shown gets under its "+N". */
private const val COUNTER_SCRIM_ALPHA = 0.45f

/**
 * The images of one message as an album: [tile] draws image `index` into a tile that [uiseAlbumLayout] places.
 * The album is as wide as the incoming constraints allow and no taller than [maxHeight]; it may come out smaller,
 * and then it reports its own size.
 *
 * Tile content should fill its tile and crop, e.g. an image with `ContentScale.Crop`: in [UiseAlbumLayoutMode.Wide]
 * a tile has the aspect ratio of its image to within a pixel, in [UiseAlbumLayoutMode.Presets] extreme ratios are
 * cropped by design.
 *
 * The layout runs in dp, with the screen density as the pixels per dp of the images, so it gives the same tiles as
 * the desktop's layout in logical pixels.
 *
 * @param sizes the pixel sizes of the images, in the order of the message. [UiseAlbumSize.Unknown] (not loaded
 *   yet) is laid out as a square.
 * @param maxVisible at most this many images are shown. When there are more, the last tile shown is darkened and
 *   says how many are hidden ("+4").
 * @param shrinkFloor an album of nothing but small images is shown at their own size, but no tile below this.
 */
@Composable
fun UiseAlbum(
    sizes: List<UiseAlbumSize>,
    modifier: Modifier = Modifier,
    mode: UiseAlbumLayoutMode = UiseAlbumLayoutMode.Wide,
    maxHeight: Dp = UiseAlbumDefaultMaxHeight,
    maxVisible: Int = Int.MAX_VALUE,
    spacing: Dp = UiseTheme.spacing.xxs,
    shape: Shape = UiseTheme.shapes.smallShape,
    minTile: Dp = UiseAlbumDefaultMinTile,
    shrinkFloor: Dp = UiseAlbumDefaultMinTile,
    tile: @Composable (index: Int) -> Unit,
) {
    val visible = min(sizes.size, max(1, maxVisible))
    val hidden = sizes.size - visible
    val cache = remember { AlbumLayoutCache() }

    Layout(
        modifier = modifier,
        content = {
            for (index in 0 until visible) {
                Box(modifier = Modifier.clip(shape)) {
                    tile(index)
                    if (hidden > 0 && index == visible - 1) AlbumCounter(hidden)
                }
            }
        },
    ) { measurables, constraints ->
        val dpPerPx = 1f / density
        // Without a width bound the album is as wide as it may be tall.
        var widthBudget = maxHeight.value.toInt()
        if (constraints.hasBoundedWidth) widthBudget = floor(constraints.maxWidth * dpPerPx).toInt()
        var heightBudget = maxHeight.value.toInt()
        if (constraints.hasBoundedHeight) heightBudget = min(heightBudget, floor(constraints.maxHeight * dpPerPx).toInt())
        val options =
            UiseAlbumLayoutOptions(
                mode = mode,
                maxWidth = widthBudget,
                maxHeight = heightBudget,
                minTile = roundHalfAway(minTile.value.toDouble()),
                shrinkFloor = roundHalfAway(shrinkFloor.value.toDouble()),
                spacing = roundHalfAway(spacing.value.toDouble()),
                devicePixelRatio = density.toDouble(),
            )
        val album = cache.layout(if (hidden > 0) sizes.subList(0, visible) else sizes, options)

        // Edges, not sizes, are converted, so that neighbours stay exactly a seam apart.
        fun px(dp: Int) = roundHalfAway(dp * density.toDouble())
        val placeables =
            measurables.mapIndexed { index, measurable ->
                val rect = album.rects[index]
                val width = px(rect.x + rect.width) - px(rect.x)
                val height = px(rect.y + rect.height) - px(rect.y)
                measurable.measure(Constraints.fixed(max(0, width), max(0, height)))
            }
        val width = constraints.constrainWidth(px(album.width))
        val height = constraints.constrainHeight(px(album.height))
        layout(width, height) {
            placeables.forEachIndexed { index, placeable ->
                val rect = album.rects[index]
                placeable.placeRelative(px(rect.x), px(rect.y))
            }
        }
    }
}

/** The darkened cover of the last tile shown: how many images are not. */
@Composable
private fun AlbumCounter(hidden: Int) {
    val locale = LocalConfiguration.current.locales[0]
    val description = pluralStringResource(R.plurals.uise_album_more_description, hidden, hidden)
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(UiseTheme.colors.scrim.copy(alpha = COUNTER_SCRIM_ALPHA))
                .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.uise_album_more, uiseCountText(hidden.toLong(), locale)),
            // Only digits and a sign: without a letter to go by, a right-to-left layout would show "4+".
            style = UiseTheme.typography.material.titleLarge.copy(textDirection = TextDirection.ContentOrLtr),
            // White on a dark fill in every theme, as on an avatar.
            color = UiseTheme.colors.onAvatar,
            maxLines = 1,
        )
    }
}

/** The last layout, as measuring runs again on every recomposition and the input rarely changes. */
private class AlbumLayoutCache {
    private var sizes: List<UiseAlbumSize>? = null
    private var options: UiseAlbumLayoutOptions? = null
    private var result: UiseAlbumLayout? = null

    fun layout(
        sizes: List<UiseAlbumSize>,
        options: UiseAlbumLayoutOptions,
    ): UiseAlbumLayout {
        val last = result
        if (last != null && sizes == this.sizes && options == this.options) return last
        return uiseAlbumLayout(sizes, options).also {
            this.sizes = sizes.toList()
            this.options = options
            result = it
        }
    }
}
