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

package com.decfile.uise.voice

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/**
 * Leaving a recording by Back or by a tap outside it: a short one is thrown away at once, a long one only after a
 * question. [UiseVoiceComposer] shows the question; [UiseVoiceRecorderScrim] shares this state with it.
 *
 * @param confirmAfterMs from how long a recording the user is asked first; 0 never asks.
 */
@Stable
class UiseVoiceDiscardState(
    val confirmAfterMs: Long = UiseVoiceRecorderDefaults.CONFIRM_DISCARD_MILLIS,
    asking: Boolean = false,
) {
    /** The question is on the screen. */
    var isAsking by mutableStateOf(asking)
        private set

    /**
     * The user wants out of the recording: asks, or sends [UiseVoiceRecorderEvent.Cancel]. Does nothing while nothing
     * is recorded, or while the finger is on the microphone.
     */
    fun request(
        state: UiseVoiceRecorderState,
        onEvent: (UiseVoiceRecorderEvent) -> Unit,
    ) {
        if (state.phase == UiseVoiceRecorderPhase.Idle || state.phase == UiseVoiceRecorderPhase.Held) return
        if (confirmAfterMs > 0 && state.elapsedMs >= confirmAfterMs) {
            isAsking = true
        } else {
            onEvent(UiseVoiceRecorderEvent.Cancel)
        }
    }

    /** The question is answered or no longer needed. */
    internal fun close() {
        isAsking = false
    }
}

@Composable
fun rememberUiseVoiceDiscardState(
    confirmAfterMs: Long = UiseVoiceRecorderDefaults.CONFIRM_DISCARD_MILLIS,
): UiseVoiceDiscardState =
    rememberSaveable(
        confirmAfterMs,
        saver =
            Saver<UiseVoiceDiscardState, Boolean>(
                save = { it.isAsking },
                restore = { UiseVoiceDiscardState(confirmAfterMs, it) },
            ),
    ) { UiseVoiceDiscardState(confirmAfterMs) }
