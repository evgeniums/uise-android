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

package com.decfile.uise.attach

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.decfile.uise.R as UiseR
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.theme.UiseTheme

private val CircleSize = 56.dp

/** What the attach sheet has to say about the last attempt. */
@Immutable
sealed interface UiseAttachMessage {
    /** [rejected] items would have gone over the limit of [maxItems]. */
    data class TooMany(val maxItems: Int, val rejected: Int) : UiseAttachMessage

    /** The camera permission was not granted; [permanently]: only the app's settings can change that. */
    data class CameraDenied(val permanently: Boolean) : UiseAttachMessage

    /** Nothing could be opened. */
    data object Failed : UiseAttachMessage
}

/**
 * One more action the app puts in the attach sheet, next to the sources of items: a tile with an icon and a name, under the
 * sources. The sheet does not close itself when it is tapped; [onClick] does what it has to, including that.
 *
 * @param selected the action is on (a toggle): shown as such, and told to a screen reader.
 */
@Immutable
data class UiseAttachExtra(
    val label: String,
    @DrawableRes val icon: Int,
    val onClick: () -> Unit,
    val selected: Boolean = false,
)

/** Defaults of [UiseAttachSheet]. */
object UiseAttachSheetDefaults {
    /**
     * The insets the sheet's content keeps clear of: the system bars and the display cutout, top and bottom. This is what a modal
     * bottom sheet uses by default **without the keyboard**: the sheet stays where it is when a keyboard goes up or down under it
     * (a page that opens it with the keyboard up, and puts the keyboard away, does not see the sheet move with it).
     */
    val windowInsets: WindowInsets
        @Composable
        get() = WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top + WindowInsetsSides.Bottom)
}

/**
 * A bottom sheet that asks where the items are to come from.
 *
 * @param onDismiss the sheet was swiped away, or a tap outside it or the back button closed it
 * @param showCamera false when no camera can be offered
 * @param extras more actions under the sources
 * @param onOpenSettings opens the app's settings; offered with a camera permission that is permanently denied
 * @param contentWindowInsets the insets the content keeps clear of; by default the sheet does not ride the keyboard
 *   ([UiseAttachSheetDefaults.windowInsets]). Pass `{ BottomSheetDefaults.modalWindowInsets }` for a sheet that does.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UiseAttachSheet(
    onPick: (UiseAttachSource) -> Unit,
    onDismiss: () -> Unit,
    showCamera: Boolean,
    modifier: Modifier = Modifier,
    message: UiseAttachMessage? = null,
    onOpenSettings: (() -> Unit)? = null,
    extras: List<UiseAttachExtra> = emptyList(),
    contentWindowInsets: @Composable () -> WindowInsets = { UiseAttachSheetDefaults.windowInsets },
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = UiseTheme.colors.surfaceContainerLow,
        contentWindowInsets = contentWindowInsets,
    ) {
        UiseAttachSheetContent(onPick, showCamera, message, onOpenSettings, extras)
    }
}

@Composable
internal fun UiseAttachSheetContent(
    onPick: (UiseAttachSource) -> Unit,
    showCamera: Boolean,
    message: UiseAttachMessage?,
    onOpenSettings: (() -> Unit)?,
    extras: List<UiseAttachExtra> = emptyList(),
) {
    val spacing = UiseTheme.spacing
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = spacing.lg, end = spacing.lg, bottom = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            val tile = Modifier.weight(1f)
            Tile(stringResource(R.string.uise_attach_photos), UiseR.drawable.uise_ic_photo, tile) { onPick(UiseAttachSource.Photos) }
            Tile(stringResource(R.string.uise_attach_file), UiseR.drawable.uise_ic_file, tile) { onPick(UiseAttachSource.File) }
            if (showCamera) {
                Tile(stringResource(R.string.uise_attach_camera), UiseR.drawable.uise_ic_camera, tile) {
                    onPick(UiseAttachSource.Camera)
                }
            }
        }
        if (extras.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                val tile = Modifier.weight(1f)
                for (extra in extras) Tile(extra.label, extra.icon, tile, extra.selected, extra.onClick)
                // The tiles of the sources have three in a row: the extras keep the same width.
                repeat((3 - extras.size).coerceAtLeast(0)) { Box(tile) }
            }
        }
        if (message != null) {
            Message(message)
            if (message is UiseAttachMessage.CameraDenied && message.permanently && onOpenSettings != null) {
                TextButton(onClick = onOpenSettings) { Text(stringResource(R.string.uise_attach_open_settings)) }
            }
        }
    }
}

@Composable
private fun Tile(label: String, icon: Int, modifier: Modifier, selected: Boolean = false, onClick: () -> Unit) {
    val colors = UiseTheme.colors
    Column(
        modifier =
            modifier
                .clip(UiseTheme.shapes.mediumShape)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { this.selected = selected }
                .padding(vertical = UiseTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(UiseTheme.spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(CircleSize).background(if (selected) colors.primaryContainer else colors.secondaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            UiseIcon(icon, contentDescription = null, tint = if (selected) colors.onPrimaryContainer else colors.onSecondaryContainer)
        }
        Text(
            text = label,
            style = UiseTheme.typography.material.labelLarge,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@Composable
private fun Message(message: UiseAttachMessage) {
    val text =
        when (message) {
            is UiseAttachMessage.TooMany -> uiseOverLimitMessage(message.maxItems, message.rejected)
            is UiseAttachMessage.CameraDenied ->
                stringResource(
                    if (message.permanently) R.string.uise_attach_camera_off else R.string.uise_attach_camera_denied
                )
            UiseAttachMessage.Failed -> stringResource(R.string.uise_attach_failed)
        }
    Text(
        text = text,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = UiseTheme.typography.material.bodyMedium,
        color = UiseTheme.colors.error,
        textAlign = TextAlign.Center,
    )
}

/** The message about [count] picked files that could not be read, for the ones that could were added. */
@Composable
internal fun uiseUnreadableMessage(count: Int): String =
    pluralStringResource(R.plurals.uise_attach_unreadable, count, count)
