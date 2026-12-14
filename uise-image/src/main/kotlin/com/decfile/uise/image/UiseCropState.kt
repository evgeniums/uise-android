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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.util.lerp

/** How close a double tap brings the picture, relative to covering the mask. */
private const val DoubleTapZoom = 2f

/** How a picture is drawn: turned by [angle] degrees clockwise, with [center] of it at the middle of the mask. */
internal data class UiseCropPose(
    /** Degrees clockwise, not limited to one round, so that a turn animates the short way. */
    val angle: Float,
    /** Screen pixels per picture pixel. */
    val scale: Float,
    /** The point of the unturned picture at the middle of the mask, as fractions of its sides. */
    val center: Offset,
)

/**
 * The state of a [UiseImageCropper] that outlives a configuration change: how the picture is turned, how close it
 * is and which part of it is under the mask.
 */
@Stable
class UiseCropState internal constructor(view: UiseCropView) {
    internal var view: UiseCropView by mutableStateOf(view)
        private set

    /** How far the picture is turned, in degrees clockwise: 0, 90, 180 or 270. */
    val rotation: Int
        get() = Math.floorMod(-90 * view.quarterTurns, 360)

    /** How close the picture is: 1 when it just covers the mask, 8 at most. */
    val zoom: Float
        get() = view.zoom

    /** The size of the picture and of the mask, known while a picture is on screen. */
    internal var bounds: Pair<Size, Size>? by mutableStateOf(null)

    /** A sharp copy of the part under the mask, while there is one. */
    internal var detail: UiseCropDetail? by mutableStateOf(null)

    private var angle by mutableFloatStateOf(-90f * view.quarterTurns)
    private var animationFrom: UiseCropPose? by mutableStateOf(null)
    internal var animationFraction: Float by mutableFloatStateOf(1f)

    /** Counts the moves that are to be animated. */
    internal var animations: Int by mutableIntStateOf(0)
        private set

    /** Turns the picture a quarter counterclockwise. Does nothing while no picture is on screen. */
    fun rotate() {
        val (image, mask) = bounds ?: return
        animateTo(uiseTurnCrop(view, image, mask))
    }

    /** Puts the picture back as it was at the start: not turned, covering the mask, in its middle. */
    fun reset() {
        animateTo(UiseCropView())
    }

    /** Fingers moved by [pan] and spread by [zoom] around [focus], measured from the middle of the mask. */
    internal fun transform(focus: Offset, pan: Offset, zoom: Float) {
        val (image, mask) = bounds ?: return
        animationFrom = null
        view = uiseTransformCrop(uiseClampCrop(view, image, mask), image, mask, focus, pan, zoom)
    }

    /** Comes [factor] times closer to the point at [focus], or moves away with a factor below 1. */
    internal fun zoomBy(factor: Float, focus: Offset = Offset.Zero) {
        val (image, mask) = bounds ?: return
        animateTo(uiseTransformCrop(view, image, mask, focus, Offset.Zero, factor))
    }

    /** A double tap at [focus]: closer around it, or back to covering the mask. */
    internal fun toggleZoom(focus: Offset) {
        if (view.zoom > 1.01f) zoomBy(1f / view.zoom) else zoomBy(DoubleTapZoom, focus)
    }

    /** How the picture is drawn now, or null while there is none. */
    internal fun pose(): UiseCropPose? {
        val (image, mask) = bounds ?: return null
        val target = poseOf(uiseClampCrop(view, image, mask), image, mask)
        val from = animationFrom ?: return target
        val fraction = animationFraction
        return UiseCropPose(
            angle = lerp(from.angle, target.angle, fraction),
            scale = lerp(from.scale, target.scale, fraction),
            center = lerp(from.center, target.center, fraction),
        )
    }

    private fun poseOf(view: UiseCropView, image: Size, mask: Size) =
        UiseCropPose(angle, uiseCropScale(view, image, mask), uiseUnturned(view.center, view.quarterTurns))

    private fun animateTo(next: UiseCropView) {
        val from = pose()
        view = next
        // The shortest way to the new angle.
        angle += (-90f * next.quarterTurns - angle).mod(360f).let { if (it > 180f) it - 360f else it }
        if (from != null) {
            animationFrom = from
            animationFraction = 0f
            animations++
        }
    }

    companion object {
        /** Saves the place of the picture, which does not depend on the size of the screen. */
        val Saver =
            listSaver<UiseCropState, Float>(
                save = {
                    listOf(it.view.quarterTurns.toFloat(), it.view.zoom, it.view.center.x, it.view.center.y)
                },
                restore = { UiseCropState(UiseCropView(it[0].toInt(), it[1], Offset(it[2], it[3]))) },
            )
    }
}

/** A [UiseCropState] that starts with the whole mask covered by the middle of the picture. */
@Composable
fun rememberUiseCropState(): UiseCropState =
    rememberSaveable(saver = UiseCropState.Saver) { UiseCropState(UiseCropView()) }
