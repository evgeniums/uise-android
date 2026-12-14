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

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.math.max
import kotlin.math.min

/*
 * Where a picture lies under the mask of the cropper.
 *
 * Nothing here depends on the size of the screen: the place is kept as a number of quarter turns, a zoom relative
 * to the smallest one that covers the mask, and the point of the picture at the middle of the mask. The part of the
 * picture under the mask then depends only on the ratio of the mask, so it survives a change of configuration,
 * and the same numbers cut the picture.
 */

/** The closest zoom, relative to the zoom at which the picture just covers the mask. */
internal const val UiseCropMaxZoom = 8f

/**
 * Where the picture is. [quarterTurns] turn it counterclockwise, [zoom] is relative to covering the mask, and
 * [center] is the point of the turned picture at the middle of the mask, as fractions of its width and height.
 */
@Immutable
internal data class UiseCropView(
    val quarterTurns: Int = 0,
    val zoom: Float = 1f,
    val center: Offset = Offset(0.5f, 0.5f),
)

/** The size of a picture of [size] after [quarterTurns]. */
internal fun uiseTurnedSize(size: Size, quarterTurns: Int): Size =
    if (quarterTurns.mod(2) == 0) size else Size(size.height, size.width)

/** Mask pixels per picture pixel at which [picture] just covers [mask]. */
internal fun uiseCoverScale(picture: Size, mask: Size): Float =
    max(mask.width / picture.width, mask.height / picture.height)

/** Mask pixels per picture pixel of [view]. */
internal fun uiseCropScale(view: UiseCropView, image: Size, mask: Size): Float =
    uiseCoverScale(uiseTurnedSize(image, view.quarterTurns), mask) * view.zoom

/** [view] with its zoom and centre within the limits, so that the whole mask lies on the picture. */
internal fun uiseClampCrop(view: UiseCropView, image: Size, mask: Size): UiseCropView {
    val zoomed = view.copy(zoom = view.zoom.coerceIn(1f, UiseCropMaxZoom))
    val picture = uiseTurnedSize(image, zoomed.quarterTurns)
    val scale = uiseCropScale(zoomed, image, mask)
    return zoomed.copy(
        center =
            Offset(
                clampCenter(zoomed.center.x, mask.width / scale / picture.width),
                clampCenter(zoomed.center.y, mask.height / scale / picture.height),
            )
    )
}

/** [covered] is the fraction of the picture that is under the mask along one side. */
private fun clampCenter(center: Float, covered: Float): Float {
    val half = min(covered / 2f, 0.5f)
    return center.coerceIn(half, 1f - half)
}

/**
 * [view] after fingers moved by [pan] and spread by [zoom] around [focus]. [focus] is where the fingers were,
 * measured from the middle of the mask, in mask pixels, as [pan] is. The picture point under [focus] stays under
 * the fingers, as far as the limits allow.
 */
internal fun uiseTransformCrop(
    view: UiseCropView,
    image: Size,
    mask: Size,
    focus: Offset,
    pan: Offset,
    zoom: Float,
): UiseCropView {
    val picture = uiseTurnedSize(image, view.quarterTurns)
    val before = uiseCropScale(view, image, mask)
    val newZoom = (view.zoom * zoom).coerceIn(1f, UiseCropMaxZoom)
    val after = uiseCropScale(view.copy(zoom = newZoom), image, mask)
    val pointX = view.center.x * picture.width + focus.x / before
    val pointY = view.center.y * picture.height + focus.y / before
    val center =
        Offset(
            (pointX - (focus.x + pan.x) / after) / picture.width,
            (pointY - (focus.y + pan.y) / after) / picture.height,
        )
    return uiseClampCrop(view.copy(zoom = newZoom, center = center), image, mask)
}

/**
 * [view] turned by a quarter counterclockwise. The same point of the picture stays at the middle of the mask and
 * the zoom over covering stays, as far as the limits allow.
 */
internal fun uiseTurnCrop(view: UiseCropView, image: Size, mask: Size): UiseCropView =
    uiseClampCrop(
        view.copy(
            quarterTurns = (view.quarterTurns + 1).mod(4),
            center = Offset(view.center.y, 1f - view.center.x),
        ),
        image,
        mask,
    )

/**
 * The part of the turned picture under the mask, in picture pixels. Only the ratio of [mask] matters, so the size
 * of the wanted output does as well as the size of the mask on screen.
 */
internal fun uiseCropRect(view: UiseCropView, image: Size, mask: Size): Rect {
    val clamped = uiseClampCrop(view, image, mask)
    val picture = uiseTurnedSize(image, clamped.quarterTurns)
    val scale = uiseCropScale(clamped, image, mask)
    val width = mask.width / scale
    val height = mask.height / scale
    val left = clamped.center.x * picture.width - width / 2f
    val top = clamped.center.y * picture.height - height / 2f
    return Rect(left, top, left + width, top + height)
}

/** A point of the turned picture, given as fractions of its sides, as fractions of the sides before the turns. */
internal fun uiseUnturned(point: Offset, quarterTurns: Int): Offset =
    when (quarterTurns.mod(4)) {
        1 -> Offset(1f - point.y, point.x)
        2 -> Offset(1f - point.x, 1f - point.y)
        3 -> Offset(point.y, 1f - point.x)
        else -> point
    }
