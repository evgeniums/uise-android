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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.decfile.uise.R as UiseR
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.theme.UiseTheme

/** The smallest height of a button: the least a finger should have to hit. */
private val TouchSize = 48.dp

private val CropperInsets: WindowInsets
    @Composable get() = WindowInsets.systemBars.union(WindowInsets.displayCutout)

/** The top bar: leaving, and what the screen is for. */
@Composable
internal fun UiseCropperTopBar(title: String, onClose: () -> Unit, modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalContentColor provides UiseViewerColors.Content) {
        Row(
            modifier
                .fillMaxWidth()
                // Dark enough behind the title and darkening towards nothing, over whatever the picture is.
                .background(
                    Brush.verticalGradient(
                        0f to UiseViewerColors.Scrim,
                        0.7f to UiseViewerColors.Scrim,
                        1f to Color.Transparent,
                    )
                )
                .windowInsetsPadding(CropperInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(UiseTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                UiseIcon(UiseR.drawable.uise_ic_x, stringResource(R.string.uise_cropper_close))
            }
            Text(
                title,
                style = UiseTheme.typography.material.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = UiseTheme.spacing.xs),
            )
        }
    }
}

/**
 * The bottom bar: Rotate and Reset, then Cancel and Done. With [oneRow], on a screen that is wider than it is high,
 * they share a row. While [busy] Done shows that it is working.
 */
@Composable
internal fun UiseCropperBottomBar(
    oneRow: Boolean,
    canEdit: Boolean,
    busy: Boolean,
    onRotate: () -> Unit,
    onReset: () -> Unit,
    onCancel: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalContentColor provides UiseViewerColors.Content) {
        val spacing = UiseTheme.spacing
        val frame =
            modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.25f to UiseViewerColors.Scrim,
                        1f to UiseViewerColors.Scrim,
                    )
                )
                .windowInsetsPadding(CropperInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .padding(horizontal = spacing.lg, vertical = spacing.md)
        if (oneRow) {
            Row(
                frame,
                horizontalArrangement = Arrangement.spacedBy(spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CancelButton(onCancel)
                Spacer(Modifier.weight(1f))
                EditButtons(canEdit, onRotate, onReset)
                Spacer(Modifier.weight(1f))
                DoneButton(canEdit, busy, onDone)
            }
        } else {
            Column(frame, verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xl, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EditButtons(canEdit, onRotate, onReset)
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CancelButton(onCancel)
                    DoneButton(canEdit, busy, onDone)
                }
            }
        }
    }
}

@Composable
private fun EditButtons(enabled: Boolean, onRotate: () -> Unit, onReset: () -> Unit) {
    FilledIconButton(
        onClick = onRotate,
        enabled = enabled,
        modifier = Modifier.size(TouchSize),
        colors =
            IconButtonDefaults.filledIconButtonColors(
                containerColor = UiseViewerColors.Control,
                contentColor = UiseViewerColors.Content,
                disabledContainerColor = UiseViewerColors.Control,
                disabledContentColor = UiseViewerColors.DisabledContent,
            ),
    ) {
        // The icon takes the colour of the button, which fades it while the button is off.
        UiseIcon(UiseR.drawable.uise_ic_rotate, stringResource(R.string.uise_cropper_rotate))
    }
    Button(
        onClick = onReset,
        enabled = enabled,
        modifier = Modifier.heightIn(min = TouchSize),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = UiseViewerColors.Control,
                contentColor = UiseViewerColors.Content,
                disabledContainerColor = UiseViewerColors.Control,
                disabledContentColor = UiseViewerColors.DisabledContent,
            ),
    ) {
        Text(stringResource(R.string.uise_cropper_reset))
    }
}

@Composable
private fun CancelButton(onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = TouchSize),
        colors = ButtonDefaults.textButtonColors(contentColor = UiseViewerColors.Content),
    ) {
        Text(stringResource(R.string.uise_cropper_cancel))
    }
}

@Composable
private fun DoneButton(enabled: Boolean, busy: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.heightIn(min = TouchSize).widthIn(min = 96.dp),
        colors =
            ButtonDefaults.buttonColors(
                disabledContainerColor = UiseViewerColors.Control,
                disabledContentColor = UiseViewerColors.DisabledContent,
            ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            // The text keeps its room while the spinner is on it, so that the button does not change its size.
            Text(stringResource(R.string.uise_cropper_done), Modifier.alpha(if (busy) 0f else 1f))
            if (busy) {
                CircularProgressIndicator(
                    Modifier.size(20.dp),
                    color = UiseViewerColors.Content,
                    strokeWidth = 2.dp,
                )
            }
        }
    }
}
