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

import androidx.compose.ui.geometry.Size
import kotlin.math.max
import kotlin.math.min

/** The strongest zoom, as a multiple of the scale at which the picture fits the screen. */
internal const val UiseMaxZoomOverFit = 8f

/** The least a double tap zooms in by, so that it does something on a picture of the screen's shape. */
internal const val UiseMinDoubleTapZoom = 2.5f

/**
 * How many times a double tap on a fitted picture zooms in: far enough to fill the viewport, at least
 * [UiseMinDoubleTapZoom] times and at most [UiseMaxZoomOverFit] times.
 */
internal fun uiseDoubleTapZoom(viewport: Size, content: Size): Float {
    if (viewport.isEmpty() || content.isEmpty()) return UiseMinDoubleTapZoom
    val fit = min(viewport.width / content.width, viewport.height / content.height)
    val fill = max(viewport.width / (content.width * fit), viewport.height / (content.height * fit))
    return max(fill, UiseMinDoubleTapZoom).coerceAtMost(UiseMaxZoomOverFit)
}
