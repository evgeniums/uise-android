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

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.max

enum class UiseQrScannerStatus {
    /** The camera was not asked for yet. */
    NeedsPermission,

    /** The camera was refused, and the system would ask again. */
    Rationale,

    /** The camera was refused for good: only the system settings can allow it. */
    Denied,
    NoCamera,
    CameraError,
    Scanning,
}

/**
 * A code seen in a camera frame.
 *
 * @param corners its corners, in pixels of the frame as the sensor delivers it.
 * @param rotationDegrees the clockwise turn that puts the frame upright.
 * @param mirrored whether the preview is a mirror image, as with a front camera.
 */
@Immutable
data class UiseQrFound(
    val corners: List<UiseQrPoint>,
    val imageWidth: Int,
    val imageHeight: Int,
    val rotationDegrees: Int = 0,
    val mirrored: Boolean = false,
)

/**
 * What [UiseQrScannerLayout] shows.
 *
 * @param torchOn whether the torch is on, or null when there is no torch to switch.
 */
@Immutable
data class UiseQrScannerUiState(
    val status: UiseQrScannerStatus,
    val torchOn: Boolean? = null,
    val canSwitchCamera: Boolean = false,
    val canPickImage: Boolean = true,
    val found: UiseQrFound? = null,
    val imageNotRecognized: Boolean = false,
)

internal fun cameraPermissionStatus(granted: Boolean, askedBefore: Boolean, showRationale: Boolean): UiseQrScannerStatus =
    when {
        granted -> UiseQrScannerStatus.Scanning
        showRationale -> UiseQrScannerStatus.Rationale
        askedBefore -> UiseQrScannerStatus.Denied
        else -> UiseQrScannerStatus.NeedsPermission
    }

/**
 * Where a point of a camera frame is in a view that shows the frame upright, filling the view and cut at the
 * sides that do not fit.
 */
internal fun mapImageToView(point: Offset, image: Size, rotationDegrees: Int, mirrored: Boolean, view: Size): Offset {
    val turn = rotationDegrees.mod(360)
    val upright =
        when (turn) {
            90 -> Offset(image.height - point.y, point.x)
            180 -> Offset(image.width - point.x, image.height - point.y)
            270 -> Offset(point.y, image.width - point.x)
            else -> point
        }
    val width = if (turn == 90 || turn == 270) image.height else image.width
    val height = if (turn == 90 || turn == 270) image.width else image.height
    val x = if (mirrored) width - upright.x else upright.x

    val scale = max(view.width / width, view.height / height)
    return Offset(
        x * scale + (view.width - width * scale) / 2,
        upright.y * scale + (view.height - height * scale) / 2,
    )
}
