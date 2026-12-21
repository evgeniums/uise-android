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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/**
 * What [UiseQrScanner] is doing. It pauses after each result, with the camera off; call [resume] to scan
 * again, for example after telling the user that the code was not the expected one.
 */
@Stable
class UiseQrScannerState internal constructor(active: Boolean, paused: Boolean) {
    /** Set to false to keep the camera off. */
    var active: Boolean by mutableStateOf(active)

    /** Whether a result was delivered and [resume] was not called yet. */
    var paused: Boolean by mutableStateOf(paused)
        private set

    fun resume() {
        paused = false
    }

    /**
     * Whether a code seen by the camera is to be delivered. If so, pauses, so that it is delivered once, unless
     * [pause] is false: a piece of something bigger (see [UiseQrScanner]'s `isPartial`) leaves the camera running.
     */
    internal fun takeCameraResult(pause: Boolean = true): Boolean {
        if (!active || paused) return false
        if (pause) paused = true
        return true
    }

    /** The user picked an image with a code: it is delivered even while paused. */
    internal fun takeImageResult() {
        paused = true
    }
}

@Composable
fun rememberUiseQrScannerState(): UiseQrScannerState =
    rememberSaveable(
        saver =
            listSaver(
                save = { listOf(it.active, it.paused) },
                restore = { UiseQrScannerState(it[0], it[1]) },
            ),
    ) {
        UiseQrScannerState(active = true, paused = false)
    }
