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

import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/** A sharp copy of what is under a mask of [mask] screen pixels, for the picture at [view]. */
internal class UiseCropDetail(val view: UiseCropView, val mask: Size, val image: ImageBitmap)

/** How long the picture has to rest before a sharp copy is made, so that none is made between two movements. */
private const val DetailSettleMillis = 200L

/** How much finer than the shown picture the screen has to be for a sharp copy to be worth it. */
private const val DetailThreshold = 1.1f

/**
 * Keeps what is under the mask sharp. The picture on screen is a reduced copy, which is coarse when zoomed far
 * into a large source: whenever the picture rests at such a place, the part under the mask is cut from the source
 * at the resolution of the screen. Runs until it is cancelled.
 */
internal suspend fun keepUiseCropSharp(state: UiseCropState, source: UiseCropSource, shown: ImageBitmap, mask: Size) {
    val picture = Size(source.size.width.toFloat(), source.size.height.toFloat())
    // Pixels of the shown copy for one pixel of the source.
    val reduction = shown.width / picture.width
    try {
        snapshotFlow { state.view to (state.animationFraction >= 1f) }
            .collectLatest { (view, still) ->
                state.detail = null
                if (!still || reduction >= 1f) return@collectLatest
                if (uiseCropScale(view, picture, mask) <= reduction * DetailThreshold) return@collectLatest
                delay(DetailSettleMillis)
                val size = IntSize(mask.width.roundToInt(), mask.height.roundToInt())
                // A failure leaves the reduced copy on screen.
                val cut = cutUiseCrop(source, view, size, allowUpscale = false)
                if (cut is UiseCropResult.Cropped) {
                    state.detail = UiseCropDetail(view, mask, cut.bitmap.asImageBitmap())
                }
            }
    } finally {
        state.detail = null
    }
}
