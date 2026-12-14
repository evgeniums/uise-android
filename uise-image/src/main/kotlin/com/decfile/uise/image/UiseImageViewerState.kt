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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/**
 * The state of a [UiseImageViewer] that outlives a configuration change: the picture on screen, whether the
 * controls are shown and how the picture is turned.
 */
@Stable
class UiseImageViewerState internal constructor(currentKey: Any?, controlsVisible: Boolean, rotation: Int) {
    /** The key of the picture on screen, or null while the viewer has none. */
    var currentKey: Any? by mutableStateOf(currentKey)
        internal set

    /** Whether the bars over the picture are shown. A tap on the picture toggles them. */
    var controlsVisible: Boolean by mutableStateOf(controlsVisible)

    /** How far the picture on screen is turned, in degrees clockwise: 0, 90, 180 or 270. */
    var rotation: Int by mutableIntStateOf(rotation)
        internal set

    /** Whether an animated picture plays. */
    var playing: Boolean by mutableStateOf(true)

    internal var selectRequest: Any? by mutableStateOf(null)

    /** Shows the picture of [key], if the viewer has it. */
    fun select(key: Any) {
        selectRequest = key
    }

    /** Turns the picture on screen a quarter counterclockwise, as the desktop does. */
    fun rotate() {
        rotation = Math.floorMod(rotation - 90, 360)
    }

    companion object {
        /** Keys must be of a type that a `Bundle` can hold. */
        val Saver =
            listSaver<UiseImageViewerState, Any?>(
                save = { listOf(it.currentKey, it.controlsVisible, it.rotation) },
                restore = { UiseImageViewerState(it[0], it[1] as Boolean, it[2] as Int) },
            )
    }
}

/** A [UiseImageViewerState] that opens on the picture of [initialKey]. */
@Composable
fun rememberUiseImageViewerState(initialKey: Any?, controlsVisible: Boolean = true): UiseImageViewerState =
    rememberSaveable(saver = UiseImageViewerState.Saver) { UiseImageViewerState(initialKey, controlsVisible, 0) }
