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

package com.decfile.uise.qr

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.theme.UiseTheme
import kotlin.math.max
import kotlin.math.min
import com.decfile.uise.R as UiseR

/** Defaults of [UiseQrScannerLayout]. */
object UiseQrScannerDefaults {
    /** The side of the viewfinder, as a part of the shorter side of the scanner. */
    const val VIEWFINDER_FRACTION = 0.7f

    // Drawn over a camera picture, whatever the theme is.
    internal val Ground = Color.Black
    internal val Shade = Color.Black.copy(alpha = 0.5f)
    internal val Brackets = Color.White

    internal val BracketLength = 32.dp
    internal val BracketWidth = 4.dp
    internal val OutlineWidth = 4.dp
    internal val NoticeIconSize = 48.dp

    /** The least room kept for the row of buttons and its padding; a taller row gets what it needs. */
    internal val ControlsHeight = 72.dp
}

/**
 * The looks of [UiseQrScanner], without camera or permission handling. It needs a bounded size.
 *
 * @param preview the camera picture, shown under the viewfinder while scanning.
 */
@Composable
fun UiseQrScannerLayout(
    state: UiseQrScannerUiState,
    modifier: Modifier = Modifier,
    onToggleTorch: () -> Unit = {},
    onSwitchCamera: () -> Unit = {},
    onPickImage: () -> Unit = {},
    onAllowCamera: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    preview: @Composable () -> Unit = {},
) {
    when (state.status) {
        UiseQrScannerStatus.Scanning -> {
            // A large font makes the buttons taller, and the viewfinder has to stay clear of them.
            var buttonsHeight by remember { mutableIntStateOf(0) }
            Box(modifier = modifier.clipToBounds().background(UiseQrScannerDefaults.Ground)) {
                preview()
                Viewfinder(state.found, buttonsHeight)
                Controls(
                    state,
                    onToggleTorch,
                    onSwitchCamera,
                    onPickImage,
                    onButtonsHeight = { buttonsHeight = it },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
        else -> Notice(state, modifier, onPickImage, onAllowCamera, onOpenSettings)
    }
}

/** A square with marked corners, the rest shaded, and the outline of a found code. */
@Composable
private fun Viewfinder(found: UiseQrFound?, buttonsHeight: Int) {
    val outline = UiseTheme.colors.primary
    val padding = UiseTheme.spacing.lg
    val corner = UiseTheme.shapes.large
    Canvas(modifier = Modifier.fillMaxSize()) {
        val shorter = min(size.width, size.height)
        // A short scanner keeps the square clear of the buttons under it, but not smaller than half of the fraction.
        val wanted = shorter * UiseQrScannerDefaults.VIEWFINDER_FRACTION
        val controls = max(UiseQrScannerDefaults.ControlsHeight.toPx(), buttonsHeight + 2 * padding.toPx())
        val side = min(wanted, size.height - 2 * controls).coerceAtLeast(wanted / 2)
        val square = Rect(Offset((size.width - side) / 2, (size.height - side) / 2), Size(side, side))

        val radius = min(corner.toPx(), side / 8)
        val shade =
            Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(Offset.Zero, size))
                addRoundRect(RoundRect(square, CornerRadius(radius)))
            }
        drawPath(shade, UiseQrScannerDefaults.Shade)
        drawBrackets(square, radius)

        if (found != null && found.corners.isNotEmpty()) {
            val image = Size(found.imageWidth.toFloat(), found.imageHeight.toFloat())
            val path = Path()
            found.corners.forEachIndexed { i, p ->
                val at = mapImageToView(Offset(p.x, p.y), image, found.rotationDegrees, found.mirrored, size)
                if (i == 0) path.moveTo(at.x, at.y) else path.lineTo(at.x, at.y)
            }
            path.close()
            drawPath(path, outline, style = Stroke(UiseQrScannerDefaults.OutlineWidth.toPx(), join = StrokeJoin.Round))
        }
    }
}

private fun DrawScope.drawBrackets(square: Rect, radius: Float) {
    val length = UiseQrScannerDefaults.BracketLength.toPx().coerceAtMost(square.width / 3)
    val style = Stroke(UiseQrScannerDefaults.BracketWidth.toPx(), cap = StrokeCap.Round)
    // Each bracket is drawn from its corner towards the middle of the square.
    listOf(
        Triple(square.topLeft, 1f, 1f),
        Triple(square.topRight, -1f, 1f),
        Triple(square.bottomRight, -1f, -1f),
        Triple(square.bottomLeft, 1f, -1f),
    ).forEach { (at, x, y) ->
        val path =
            Path().apply {
                moveTo(at.x, at.y + y * length)
                lineTo(at.x, at.y + y * radius)
                quadraticTo(at.x, at.y, at.x + x * radius, at.y)
                lineTo(at.x + x * length, at.y)
            }
        drawPath(path, UiseQrScannerDefaults.Brackets, style = style)
    }
}

@Composable
private fun Controls(
    state: UiseQrScannerUiState,
    onToggleTorch: () -> Unit,
    onSwitchCamera: () -> Unit,
    onPickImage: () -> Unit,
    onButtonsHeight: (Int) -> Unit,
    modifier: Modifier,
) {
    val spacing = UiseTheme.spacing
    Column(
        modifier = modifier.padding(spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        if (state.imageNotRecognized) {
            Surface(color = UiseTheme.colors.errorContainer, shape = UiseTheme.shapes.smallShape) {
                Text(
                    text = stringResource(R.string.uise_qr_not_found),
                    modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.sm),
                    style = UiseTheme.typography.material.bodyMedium,
                    color = UiseTheme.colors.onErrorContainer,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Row(
            modifier = Modifier.onSizeChanged { onButtonsHeight(it.height) },
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val torchOn = state.torchOn
            if (torchOn != null) {
                FilledTonalIconButton(onClick = onToggleTorch) {
                    UiseIcon(
                        if (torchOn) UiseR.drawable.uise_ic_bolt_off else UiseR.drawable.uise_ic_bolt,
                        contentDescription =
                            stringResource(if (torchOn) R.string.uise_qr_torch_off else R.string.uise_qr_torch_on),
                    )
                }
            }
            if (state.canPickImage) {
                FilledTonalButton(onClick = onPickImage, modifier = Modifier.weight(1f, fill = false)) {
                    UiseIcon(UiseR.drawable.uise_ic_photo, contentDescription = null)
                    Text(stringResource(R.string.uise_qr_scan_image), modifier = Modifier.padding(start = spacing.sm))
                }
            }
            if (state.canSwitchCamera) {
                FilledTonalIconButton(onClick = onSwitchCamera) {
                    UiseIcon(
                        UiseR.drawable.uise_ic_camera_rotate,
                        contentDescription = stringResource(R.string.uise_qr_switch_camera),
                    )
                }
            }
        }
    }
}

/** A state without a camera picture: what is wrong, and what can be done about it. */
@Composable
private fun Notice(
    state: UiseQrScannerUiState,
    modifier: Modifier,
    onPickImage: () -> Unit,
    onAllowCamera: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val status = state.status
    val message =
        when (status) {
            UiseQrScannerStatus.NeedsPermission -> R.string.uise_qr_permission
            UiseQrScannerStatus.Rationale -> R.string.uise_qr_permission_rationale
            UiseQrScannerStatus.Denied -> R.string.uise_qr_permission_denied
            UiseQrScannerStatus.NoCamera -> R.string.uise_qr_no_camera
            else -> R.string.uise_qr_camera_error
        }
    val asks = status == UiseQrScannerStatus.NeedsPermission || status == UiseQrScannerStatus.Rationale
    Surface(modifier = modifier, color = UiseTheme.colors.surface) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(UiseTheme.spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(UiseTheme.spacing.md, Alignment.CenterVertically),
        ) {
            UiseIcon(
                if (asks) UiseR.drawable.uise_ic_camera else UiseR.drawable.uise_ic_camera_off,
                contentDescription = null,
                size = UiseQrScannerDefaults.NoticeIconSize,
                tint = UiseTheme.colors.onSurfaceVariant,
            )
            Text(
                text = stringResource(message),
                style = UiseTheme.typography.material.bodyLarge,
                color = UiseTheme.colors.onSurface,
                textAlign = TextAlign.Center,
            )
            if (asks) {
                Button(onClick = onAllowCamera) { Text(stringResource(R.string.uise_qr_allow_camera)) }
            }
            if (status == UiseQrScannerStatus.Denied) {
                Button(onClick = onOpenSettings) { Text(stringResource(R.string.uise_qr_open_settings)) }
            }
            if (state.canPickImage) {
                TextButton(onClick = onPickImage) { Text(stringResource(R.string.uise_qr_scan_image)) }
            }
            if (state.imageNotRecognized) {
                Text(
                    text = stringResource(R.string.uise_qr_not_found),
                    style = UiseTheme.typography.material.bodyMedium,
                    color = UiseTheme.colors.error,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
