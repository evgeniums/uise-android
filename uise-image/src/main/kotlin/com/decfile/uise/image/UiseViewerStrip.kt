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

package com.decfile.uise.image

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseTheme

internal const val UiseStripTag = "uise-viewer-strip"

/** The size of a picture of the strip, as on the desktop (44 px there). */
private val ThumbnailSize = 44.dp

/**
 * Small pictures of [items] in [range]; the one at [current] is marked. They are drawn from the placeholders
 * only: the strip never loads a picture.
 */
@Composable
internal fun UiseViewerStrip(
    items: List<UiseViewerItem>,
    range: IntRange,
    current: Int,
    onSelect: (UiseViewerItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shown = items.subList(range.first, range.last + 1)
    val list = rememberLazyListState(initialFirstVisibleItemIndex = current - range.first)
    LaunchedEffect(current, range) { list.animateScrollToItem((current - range.first - 2).coerceAtLeast(0)) }
    val label = stringResource(R.string.uise_viewer_strip)
    val shape = UiseTheme.shapes.extraSmallShape

    LazyRow(
        state = list,
        modifier = modifier.testTag(UiseStripTag).semantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.xs),
        contentPadding = PaddingValues(horizontal = UiseTheme.spacing.lg),
    ) {
        itemsIndexed(shown, key = { _, item -> item.key }) { offset, item ->
            val selected = range.first + offset == current
            val description = item.caption ?: item.title ?: stringResource(R.string.uise_viewer_image)
            Box(
                Modifier.size(ThumbnailSize)
                    .clip(shape)
                    .then(if (selected) Modifier.border(2.dp, UiseViewerColors.Content, shape) else Modifier)
                    .background(UiseViewerColors.Scrim)
                    .clickable { onSelect(item) }
                    .semantics {
                        contentDescription = description
                        this.selected = selected
                    },
            ) {
                val placeholder = item.placeholder
                if (placeholder != null) {
                    Image(
                        bitmap = placeholder,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(ThumbnailSize).alpha(if (selected) 1f else 0.6f),
                    )
                }
            }
        }
    }
}
