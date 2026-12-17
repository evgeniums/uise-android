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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.decfile.uise.R as UiseR
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.theme.UiseTheme

/** How many actions get a button of their own in the bottom bar; the others go into the menu. */
internal const val UiseViewerBarActions = 3

/** The actions of the bottom bar: the first [UiseViewerBarActions] of those that are not [UiseViewerAction.inBar] false. */
internal fun uiseBarActions(all: List<UiseViewerAction>): List<UiseViewerAction> =
    all.filter { it.inBar }.take(UiseViewerBarActions)

/** The actions of the menu: every one the bottom bar does not show, in their order. */
internal fun uiseMenuActions(all: List<UiseViewerAction>): List<UiseViewerAction> = all - uiseBarActions(all).toSet()

/**
 * The room the bars leave to the system: where the system bars are even while they are hidden, so that the
 * bars of the viewer do not move when the system bars go and come back.
 */
private val UiseViewerInsets: WindowInsets
    @Composable get() = WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout)

/** The longest a caption is shown before it scrolls. */
private val CaptionMaxHeight = 160.dp

/** The top bar: close, who and when, the place in the sequence, and the menu of the other actions. */
@Composable
internal fun UiseViewerTopBar(
    item: UiseViewerItem?,
    counter: String?,
    menuActions: List<UiseViewerAction>,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalContentColor provides UiseViewerColors.Content) {
        Row(
            modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(UiseViewerColors.Scrim, Color.Transparent)))
                .windowInsetsPadding(UiseViewerInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(UiseTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                UiseIcon(UiseR.drawable.uise_ic_x, stringResource(R.string.uise_viewer_close))
            }
            Column(Modifier.weight(1f).padding(horizontal = UiseTheme.spacing.xs)) {
                // Without a title the counter takes its place; otherwise it follows the subtitle.
                val title = item?.title ?: counter
                val second = listOfNotNull(item?.subtitle, counter.takeIf { item?.title != null })
                if (title != null) {
                    val style = UiseTheme.typography.material.titleMedium
                    Text(
                        title,
                        style = if (item?.title != null) style.directedByContent() else style,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (second.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm)) {
                        second.forEachIndexed { index, text ->
                            val style = UiseTheme.typography.material.bodySmall
                            Text(
                                text,
                                // The first is the caller's subtitle; the counter is a translated text.
                                style = if (index == 0 && item?.subtitle != null) style.directedByContent() else style,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = if (index == 0) Modifier.weight(1f, fill = false) else Modifier,
                            )
                        }
                    }
                }
            }
            if (item != null && menuActions.isNotEmpty()) {
                ActionMenu(item, menuActions)
            }
        }
    }
}

@Composable
private fun ActionMenu(item: UiseViewerItem, actions: List<UiseViewerAction>) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) {
        UiseIcon(UiseR.drawable.uise_ic_dots_vertical, stringResource(R.string.uise_viewer_more))
    }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        actions.forEach { action ->
            DropdownMenuItem(
                text = { Text(action.label) },
                leadingIcon = { UiseIcon(action.icon, contentDescription = null) },
                onClick = {
                    open = false
                    action.onClick(item)
                },
            )
        }
    }
}

/** The bottom bar: the caption, the strip, and the buttons for play, rotate and the first actions. */
@Composable
internal fun UiseViewerBottomBar(
    item: UiseViewerItem?,
    barActions: List<UiseViewerAction>,
    animated: Boolean,
    playing: Boolean,
    onPlayPause: () -> Unit,
    onRotate: () -> Unit,
    strip: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalContentColor provides UiseViewerColors.Content) {
        Column(
            modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, UiseViewerColors.Scrim)))
                .windowInsetsPadding(
                    UiseViewerInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                )
                .padding(vertical = UiseTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm),
        ) {
            val caption = item?.caption
            if (!caption.isNullOrBlank()) {
                Text(
                    caption,
                    style = UiseTheme.typography.message.directedByContent(),
                    modifier =
                        Modifier.heightIn(max = CaptionMaxHeight)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = UiseTheme.spacing.lg),
                )
            }
            strip?.invoke()
            if (item != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    if (animated) {
                        IconButton(onClick = onPlayPause) {
                            if (playing) {
                                UiseIcon(UiseR.drawable.uise_ic_player_pause, stringResource(R.string.uise_viewer_pause))
                            } else {
                                UiseIcon(UiseR.drawable.uise_ic_player_play, stringResource(R.string.uise_viewer_play))
                            }
                        }
                    }
                    IconButton(onClick = onRotate) {
                        UiseIcon(UiseR.drawable.uise_ic_rotate, stringResource(R.string.uise_viewer_rotate))
                    }
                    barActions.forEach { action ->
                        IconButton(onClick = { action.onClick(item) }) { UiseIcon(action.icon, action.label) }
                    }
                }
            }
        }
    }
}

/** The caller's text takes its direction from its content, so that a Latin text reads right in a right-to-left layout. */
private fun TextStyle.directedByContent(): TextStyle = copy(textDirection = TextDirection.Content)
