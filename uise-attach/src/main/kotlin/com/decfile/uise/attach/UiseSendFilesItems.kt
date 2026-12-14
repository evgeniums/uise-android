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

import android.text.format.Formatter
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.decfile.uise.R as UiseR
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.theme.UiseTheme
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val TileMinHeight = 96.dp
private val TileMaxHeight = 280.dp

/** The most a preview may take of [space], the height between the title and the comment field: half of it. */
internal fun uiseMaxPhotoHeight(space: Dp): Dp = (space / 2).coerceIn(TileMinHeight, TileMaxHeight)
private val LeadSize = 36.dp
private val LeadIconSize = 20.dp
private val RowMinHeight = 48.dp
private val MenuGroundSize = 36.dp

/** A thumbnail in a circle is cut from the middle; past this shape it is stretched rather than decoded larger. */
private const val LeadShapeLimit = 8f
private const val MenuGroundAlpha = 0.8f

/** Something that can be done with one item. */
internal class UiseItemAction(val label: String, @DrawableRes val icon: Int, val run: () -> Unit)

@Composable
internal fun itemActions(onEditImage: (() -> Unit)?, onRename: () -> Unit, onRemove: () -> Unit): List<UiseItemAction> =
    listOfNotNull(
        onEditImage?.let {
            UiseItemAction(stringResource(R.string.uise_attach_edit), UiseR.drawable.uise_ic_photo, it)
        },
        UiseItemAction(stringResource(R.string.uise_attach_rename), UiseR.drawable.uise_ic_pencil, onRename),
        UiseItemAction(stringResource(R.string.uise_attach_remove), UiseR.drawable.uise_ic_x, onRemove),
    )

/** The actions of an item as actions of its node, for a screen reader. */
private fun List<UiseItemAction>.forAccessibility(): List<CustomAccessibilityAction> = map { action ->
    CustomAccessibilityAction(action.label) {
        action.run()
        true
    }
}

@Composable
private fun ItemMenu(name: String, actions: List<UiseItemAction>, onPicture: Boolean = false) {
    var open by rememberSaveable { mutableStateOf(false) }
    val description = stringResource(R.string.uise_attach_options_of, name)
    val colors = UiseTheme.colors
    // Over a picture the button has a dark circle of its own in either theme: a light one would be lost on a
    // light picture.
    val ground = if (colors.isLight) colors.inverseSurface else colors.surface
    val content = if (colors.isLight) colors.inverseOnSurface else colors.onSurface
    Box {
        IconButton(onClick = { open = true }) {
            Box(
                modifier =
                    if (onPicture) {
                        Modifier.size(MenuGroundSize).background(ground.copy(alpha = MenuGroundAlpha), CircleShape)
                    } else {
                        Modifier
                    },
                contentAlignment = Alignment.Center,
            ) {
                UiseIcon(
                    UiseR.drawable.uise_ic_dots_vertical,
                    contentDescription = description,
                    size = LeadIconSize,
                    tint = if (onPicture) content else colors.onSurfaceVariant,
                )
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            actions.forEach { action ->
                DropdownMenuItem(
                    text = { Text(action.label) },
                    leadingIcon = { UiseIcon(action.icon, contentDescription = null) },
                    onClick = {
                        open = false
                        action.run()
                    },
                )
            }
        }
    }
}

/** An item shown as the photo it is: whole, as wide as the list, no taller than [maxHeight]. */
@Composable
internal fun PhotoTile(
    item: UiseAttachItem,
    thumbnails: UiseThumbnails,
    actions: List<UiseItemAction>,
    maxHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val height = (maxWidth * (item.height.toFloat() / item.width)).coerceIn(TileMinHeight, maxHeight)
        // The longest side of the picture as it is drawn, so that no more than that is decoded.
        val side =
            with(density) {
                val drawn = min(maxWidth.toPx() / item.width, height.toPx() / item.height)
                (max(item.width, item.height) * drawn).roundToInt().coerceAtLeast(1)
            }
        val bitmap = rememberThumbnail(thumbnails, item, side)
        Box(
            modifier =
                Modifier.fillMaxWidth()
                    .height(height)
                    .clip(UiseTheme.shapes.mediumShape)
                    .background(UiseTheme.colors.surfaceContainerHigh)
                    .semantics(mergeDescendants = true) {
                        contentDescription = item.name
                        customActions = actions.forAccessibility()
                    },
            contentAlignment = Alignment.Center,
        ) {
            if (bitmap != null) {
                Image(bitmap, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            } else {
                UiseIcon(
                    UiseR.drawable.uise_ic_photo,
                    contentDescription = null,
                    tint = UiseTheme.colors.onSurfaceVariant,
                )
            }
        }
        Box(Modifier.align(Alignment.TopEnd)) {
            ItemMenu(item.name, actions, onPicture = true)
        }
    }
}

/** An item shown as a file: its type or its picture, its name and its size. */
@Composable
internal fun FileRow(
    item: UiseAttachItem,
    thumbnails: UiseThumbnails,
    actions: List<UiseItemAction>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val typography = UiseTheme.typography.material
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = RowMinHeight)
                .semantics(mergeDescendants = true) { customActions = actions.forAccessibility() },
        horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FileLead(item, thumbnails)
        Column(Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = typography.bodyMedium.copy(textDirection = TextDirection.Content),
                maxLines = 1,
                overflow = TextOverflow.MiddleEllipsis,
            )
            if (item.size >= 0) {
                Text(
                    text = Formatter.formatShortFileSize(context, item.size),
                    style = typography.bodySmall,
                    color = UiseTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        ItemMenu(item.name, actions)
    }
}

@Composable
private fun FileLead(item: UiseAttachItem, thumbnails: UiseThumbnails) {
    val colors = UiseTheme.colors
    val picture = item.mimeType.startsWith("image/") && item.width > 0 && item.height > 0
    val bitmap =
        if (picture) {
            val shape = max(item.width, item.height).toFloat() / min(item.width, item.height)
            val side = with(LocalDensity.current) { ceil(LeadSize.toPx() * min(shape, LeadShapeLimit)).toInt() }
            rememberThumbnail(thumbnails, item, side)
        } else {
            null
        }
    Box(
        modifier = Modifier.size(LeadSize).clip(CircleShape).background(colors.primary),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            UiseIcon(
                uiseFileIcon(item.name, item.mimeType),
                contentDescription = null,
                size = LeadIconSize,
                tint = colors.onPrimary,
            )
        }
    }
}

/** The options of the send that mean something for the items listed. */
@Composable
internal fun SendOptionRows(state: UiseSendFilesState) {
    val options = state.options
    val rows = uiseSendOptionRows(state.items.any(state.limits::isPhoto), state.items.size)
    Column(Modifier.fillMaxWidth()) {
        if (rows.fullQuality) {
            CheckRow(R.string.uise_attach_full_quality, options.fullQuality) {
                state.options = options.copy(fullQuality = it)
            }
        }
        if (rows.asDocuments) {
            CheckRow(R.string.uise_attach_as_documents, options.asDocuments) {
                state.options = options.copy(asDocuments = it)
            }
        }
        if (rows.groupItems) {
            CheckRow(R.string.uise_attach_group, options.groupItems) {
                state.options = options.copy(groupItems = it)
            }
        }
        if (rows.rememberChoice) {
            CheckRow(R.string.uise_attach_remember, options.rememberChoice) {
                state.options = options.copy(rememberChoice = it)
            }
        }
    }
}

@Composable
private fun CheckRow(label: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .heightIn(min = RowMinHeight)
                .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.padding(start = UiseTheme.spacing.xxs))
        Text(stringResource(label), style = UiseTheme.typography.material.bodyLarge)
    }
}

/** Asks for another name of a file, with the part before the extension selected. */
@Composable
internal fun RenameDialog(name: String, onRename: (String) -> Unit, onDismiss: () -> Unit) {
    var value by
        rememberSaveable(stateSaver = TextFieldValue.Saver) {
            val dot = name.lastIndexOf('.')
            mutableStateOf(TextFieldValue(name, TextRange(0, if (dot > 0) dot else name.length)))
        }
    val valid = value.text.trim().let { safeName(it) == it }
    val focus = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.uise_attach_rename)) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                singleLine = true,
                isError = !valid,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (valid) onRename(value.text) }),
            )
            LaunchedEffect(Unit) { focus.requestFocus() }
        },
        confirmButton = {
            TextButton(onClick = { onRename(value.text) }, enabled = valid) {
                Text(stringResource(R.string.uise_attach_rename_confirm))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.uise_attach_cancel)) } },
    )
}
