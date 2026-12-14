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

import java.util.Locale
import kotlin.math.roundToLong

/** The times the recorder shows. */
internal object VoiceTime {
    /** "m:ss.t", or "h:mm:ss.t" from one hour up. Tenths are cut off, so no time shows before it has come. */
    fun format(
        millis: Long,
        locale: Locale = Locale.getDefault(),
    ): String {
        val ms = millis.coerceAtLeast(0)
        val seconds = ms / 1000
        val tenths = ms / 100 % 10
        val hours = seconds / 3600
        return if (hours > 0) {
            String.format(locale, "%d:%02d:%02d.%d", hours, seconds / 60 % 60, seconds % 60, tenths)
        } else {
            String.format(locale, "%d:%02d.%d", seconds / 60, seconds % 60, tenths)
        }
    }

    /**
     * The length the recorder shows: all that has been recorded, or, while it is paused or playing, the part between the
     * crop handles, which is the length of the message that would be sent.
     */
    fun keptMillis(state: UiseVoiceRecorderState): Long = (endMillis(state) - startMillis(state)).coerceAtLeast(0)

    /** Where the playback is, counted from the start of the kept part. */
    fun positionMillis(state: UiseVoiceRecorderState): Long =
        (state.playbackMs - startMillis(state)).coerceIn(0, keptMillis(state))

    private fun startMillis(state: UiseVoiceRecorderState) =
        if (state.reviewing) (state.crop.start.toDouble() * state.elapsedMs).roundToLong() else 0

    private fun endMillis(state: UiseVoiceRecorderState) =
        if (state.reviewing) (state.crop.end.toDouble() * state.elapsedMs).roundToLong() else state.elapsedMs
}

internal val UiseVoiceRecorderState.reviewing: Boolean
    get() = phase == UiseVoiceRecorderPhase.Paused || phase == UiseVoiceRecorderPhase.Listening
