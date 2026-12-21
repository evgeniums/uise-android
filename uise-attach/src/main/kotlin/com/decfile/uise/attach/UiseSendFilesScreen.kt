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

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.decfile.uise.R as UiseR
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.theme.UiseTheme

private val TouchSize = 48.dp
private val TopBarHeight = 64.dp
private const val CommentLines = 4
private const val OptionsKey = "uise-send-options"

/**
 * The screen shown before files are sent: the items to check, rename, remove or edit, the options of the send and
 * a comment.
 *
 * The caller stops showing it on [onResult]. Back and the cross are a cancel, and so is removing the last item.
 *
 * @param onAddMore the user asks for more items; null hides the button
 * @param onEditImage hands an image out to be edited, whether it is shown as a photo or as a file; the caller
 *   puts the result back with [UiseSendFilesState.replaceImage]. Null hides the action
 * @param commentSuggestions shown above the comment field, for suggestions of what is being typed; it reads and
 *   changes [UiseSendFilesState.comment] of the state it is given
 */
@Composable
fun UiseSendFilesScreen(
    state: UiseSendFilesState,
    onResult: (UiseSendFilesResult) -> Unit,
    modifier: Modifier = Modifier,
    onAddMore: (() -> Unit)? = null,
    onEditImage: ((UiseAttachItem) -> Unit)? = null,
    commentSuggestions: (@Composable (UiseSendFilesState) -> Unit)? = null,
) {
    val context = LocalContext.current
    val thumbnails = LocalUiseThumbnails.current ?: remember(context) { UiseDecodedThumbnails(context) }
    val cancel = { onResult(UiseSendFilesResult.Cancel(state.comment.text)) }
    BackHandler(onBack = cancel)

    var renaming by rememberSaveable { mutableStateOf<String?>(null) }
    val remove = { item: UiseAttachItem ->
        state.remove(item.key)
        if (state.items.isEmpty()) cancel()
    }

    val snackbar = remember { SnackbarHostState() }
    val overLimit = state.rejected?.let { uiseOverLimitMessage(state.limits.maxItems, it) }
    val unreadable = state.unreadable?.let { uiseUnreadableMessage(it) }
    LaunchedEffect(overLimit, unreadable) {
        val notice = overLimit ?: unreadable
        if (notice != null) {
            snackbar.showSnackbar(notice)
            if (overLimit != null) state.rejected = null else state.unreadable = null
        }
    }

    // The bars of the system but not the keyboard: previews must not change size while the comment is typed.
    val bars = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()
    val barsHeight = bars.calculateTopPadding() + bars.calculateBottomPadding()
    val commentBarHeight = TouchSize + UiseTheme.spacing.xs * 2

    Surface(modifier = modifier.fillMaxSize(), color = UiseTheme.colors.surface) {
        BoxWithConstraints {
            val maxPhotoHeight = uiseMaxPhotoHeight(maxHeight - barsHeight - TopBarHeight - commentBarHeight)
            Column(Modifier.safeDrawingPadding()) {
                TopBar(title = sendTitle(state), onClose = cancel)
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    ItemList(
                        state = state,
                        thumbnails = thumbnails,
                        maxPhotoHeight = maxPhotoHeight,
                        onEditImage = onEditImage,
                        onRename = { renaming = it.key },
                        onRemove = remove,
                    )
                    SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
                }
                commentSuggestions?.invoke(state)
                CommentBar(
                    state = state,
                    onAddMore = onAddMore,
                    onSend = {
                        onResult(UiseSendFilesResult.Send(state.items, state.options, state.comment.text))
                    },
                )
            }
        }
    }

    state.items
        .firstOrNull { it.key == renaming }
        ?.let { item ->
            RenameDialog(
                name = item.name,
                onRename = {
                    state.rename(item.key, it)
                    renaming = null
                },
                onDismiss = { renaming = null },
            )
        }
}

/** The message about an addition of [rejected] items that would have gone over [maxItems]. */
@Composable
internal fun uiseOverLimitMessage(maxItems: Int, rejected: Int): String =
    stringResource(
        R.string.uise_attach_over_limit,
        pluralStringResource(R.plurals.uise_attach_limit, maxItems, maxItems),
        pluralStringResource(R.plurals.uise_attach_rejected, rejected, rejected),
    )

@Composable
private fun sendTitle(state: UiseSendFilesState): String {
    val count = state.items.size
    return when (uiseSendTitle(count, state.items.count(state::shownAsPhoto))) {
        UiseSendTitle.Empty -> stringResource(R.string.uise_attach_title_empty)
        UiseSendTitle.OneImage -> stringResource(R.string.uise_attach_title_image)
        UiseSendTitle.OneFile -> stringResource(R.string.uise_attach_title_file)
        UiseSendTitle.Images -> pluralStringResource(R.plurals.uise_attach_title_images, count, count)
        UiseSendTitle.Files -> pluralStringResource(R.plurals.uise_attach_title_files, count, count)
    }
}

@Composable
private fun TopBar(title: String, onClose: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = TopBarHeight).padding(horizontal = UiseTheme.spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClose) {
            UiseIcon(UiseR.drawable.uise_ic_x, contentDescription = stringResource(R.string.uise_attach_cancel))
        }
        Text(
            text = title,
            modifier = Modifier.weight(1f).padding(end = UiseTheme.spacing.lg),
            style = UiseTheme.typography.material.titleLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ItemList(
    state: UiseSendFilesState,
    thumbnails: UiseThumbnails,
    maxPhotoHeight: Dp,
    onEditImage: ((UiseAttachItem) -> Unit)?,
    onRename: (UiseAttachItem) -> Unit,
    onRemove: (UiseAttachItem) -> Unit,
) {
    val spacing = UiseTheme.spacing
    val motion = UiseTheme.motion
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = spacing.lg, vertical = spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        items(state.items, key = { it.key }) { item ->
            val animated =
                if (motion.enabled) {
                    Modifier.animateItem(motion.medium(), motion.medium(), motion.medium())
                } else {
                    Modifier
                }
            val photo = state.shownAsPhoto(item)
            val actions =
                itemActions(
                    onEditImage = onEditImage?.takeIf { state.limits.isImage(item) }?.let { edit -> { edit(item) } },
                    onRename = { onRename(item) },
                    onRemove = { onRemove(item) },
                )
            if (photo) {
                PhotoTile(item, thumbnails, actions, maxPhotoHeight, animated)
            } else {
                FileRow(item, thumbnails, actions, animated)
            }
        }
        item(key = OptionsKey) { SendOptionRows(state) }
    }
}

@Composable
private fun CommentBar(state: UiseSendFilesState, onAddMore: (() -> Unit)?, onSend: () -> Unit) {
    val spacing = UiseTheme.spacing
    val colors = UiseTheme.colors
    val textStyle =
        UiseTheme.typography.material.bodyLarge.copy(color = colors.onSurface, textDirection = TextDirection.Content)
    val label = stringResource(R.string.uise_attach_comment)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.sm, vertical = spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        verticalAlignment = Alignment.Bottom,
    ) {
        Row(
            modifier =
                Modifier.weight(1f)
                    .heightIn(min = TouchSize)
                    .background(colors.surfaceContainerHigh, UiseTheme.shapes.extraLargeShape),
            verticalAlignment = Alignment.Bottom,
        ) {
            if (onAddMore != null) {
                IconButton(
                    onClick = onAddMore,
                    enabled = state.remaining > 0,
                    colors = IconButtonDefaults.iconButtonColors(contentColor = colors.onSurfaceVariant),
                ) {
                    UiseIcon(UiseR.drawable.uise_ic_message_plus, contentDescription = stringResource(R.string.uise_attach_add))
                }
            }
            BasicTextField(
                value = state.comment,
                onValueChange = { state.comment = it },
                modifier =
                    Modifier.weight(1f)
                        .padding(start = if (onAddMore == null) spacing.lg else 0.dp, end = spacing.lg)
                        .padding(vertical = spacing.md)
                        .semantics { contentDescription = label },
                textStyle = textStyle,
                cursorBrush = SolidColor(colors.primary),
                maxLines = CommentLines,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                decorationBox = { field ->
                    Box {
                        if (state.comment.text.isEmpty()) {
                            Text(
                                text = label,
                                style = textStyle,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        field()
                    }
                },
            )
        }
        FilledIconButton(onClick = onSend, enabled = state.items.isNotEmpty(), modifier = Modifier.size(TouchSize)) {
            val mirrored = LocalLayoutDirection.current == LayoutDirection.Rtl
            UiseIcon(
                UiseR.drawable.uise_ic_send,
                contentDescription = stringResource(R.string.uise_attach_send),
                modifier = Modifier.scale(scaleX = if (mirrored) -1f else 1f, scaleY = 1f),
            )
        }
    }
}
