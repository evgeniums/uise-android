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

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import com.decfile.uise.components.UiseCropRange
import com.decfile.uise.components.UiseWaveformBarDefaults

/** Where the recorder is. */
enum class UiseVoiceRecorderPhase {
    /** Nothing is being recorded. */
    Idle,

    /** The finger holds the microphone button: recording. */
    Held,

    /** Recording goes on with the finger lifted. */
    Pinned,

    /** Recording is paused: it can be listened to, cut and commented, or resumed. */
    Paused,

    /** The paused recording is playing. */
    Listening,
}

/** What the user did. [UiseVoiceRecorderState.reduce] says where each leads. */
sealed interface UiseVoiceRecorderEvent {
    /** A recording begins. [locked] when it needs no finger on the button, as for a screen reader. */
    data class Start(
        val locked: Boolean,
    ) : UiseVoiceRecorderEvent

    /** The finger slid to the lock, or was lost: recording goes on without it. */
    data object Lock : UiseVoiceRecorderEvent

    /** Throw the recording away. */
    data object Cancel : UiseVoiceRecorderEvent

    data object Pause : UiseVoiceRecorderEvent

    data object Resume : UiseVoiceRecorderEvent

    /** Play what has been recorded. */
    data object Listen : UiseVoiceRecorderEvent

    data object StopListening : UiseVoiceRecorderEvent

    /** Move the playback to [fraction] of the recording. */
    data class Seek(
        val fraction: Float,
    ) : UiseVoiceRecorderEvent

    data class Crop(
        val range: UiseCropRange,
    ) : UiseVoiceRecorderEvent

    data class CommentChange(
        val text: String,
    ) : UiseVoiceRecorderEvent

    /** Send the part of the recording within [crop], with [comment]. [UiseCropRange.Full] means untrimmed. */
    data class Send(
        val comment: String,
        val crop: UiseCropRange,
    ) : UiseVoiceRecorderEvent

    /** The hint about a too short recording has been shown long enough. */
    data object TooShortHintShown : UiseVoiceRecorderEvent
}

/**
 * Everything the recorder shows. The caller owns it: it keeps the recording, sets the time, the waveform and the
 * playback position, and moves the phase when the user does something.
 *
 * The usual way to handle an event is [reduce]:
 * ```
 * val next = state.reduce(event)
 * if (next != state) {
 *     state = next
 *     // start, pause, resume or discard the recorder, send the message …
 * }
 * ```
 * An event that does not apply to the current phase leaves the state as it is, so it can be told apart this way. The
 * caller may also move elsewhere than [reduce] does, for example back to [UiseVoiceRecorderPhase.Idle] when the
 * microphone cannot be opened.
 *
 * @param elapsedMs how much has been recorded. While paused it is the length of the whole recording.
 * @param waveform values of 0..255 of what has been recorded.
 * @param playbackMs where the playback of the recording is, counted from its start.
 * @param crop the part to send.
 * @param minimumCrop the smallest part the handles allow, as a fraction of the whole.
 * @param comment the text that goes with the message.
 * @param tooShort the last recording was dropped as too short; the button shows a hint about it.
 */
@Immutable
data class UiseVoiceRecorderState(
    val phase: UiseVoiceRecorderPhase = UiseVoiceRecorderPhase.Idle,
    val elapsedMs: Long = 0,
    val waveform: List<Int> = emptyList(),
    val playbackMs: Long = 0,
    val crop: UiseCropRange = UiseCropRange.Full,
    val minimumCrop: Float = UiseWaveformBarDefaults.MINIMUM_CROP,
    val comment: String = "",
    val tooShort: Boolean = false,
) {
    /** The default move for [event]: the state the recorder shows next. */
    fun reduce(event: UiseVoiceRecorderEvent): UiseVoiceRecorderState =
        when (event) {
            is UiseVoiceRecorderEvent.Start ->
                // Each recording starts from scratch.
                ifIn(UiseVoiceRecorderPhase.Idle) {
                    idle().copy(
                        phase = if (event.locked) UiseVoiceRecorderPhase.Pinned else UiseVoiceRecorderPhase.Held,
                    )
                }

            UiseVoiceRecorderEvent.Lock ->
                ifIn(UiseVoiceRecorderPhase.Held) { copy(phase = UiseVoiceRecorderPhase.Pinned) }

            UiseVoiceRecorderEvent.Cancel -> if (phase == UiseVoiceRecorderPhase.Idle) this else idle()

            UiseVoiceRecorderEvent.Pause ->
                // Each pause shows the whole recording again, from its start.
                ifIn(UiseVoiceRecorderPhase.Pinned) {
                    copy(phase = UiseVoiceRecorderPhase.Paused, playbackMs = 0, crop = UiseCropRange.Full)
                }

            UiseVoiceRecorderEvent.Resume ->
                ifIn(UiseVoiceRecorderPhase.Paused) { copy(phase = UiseVoiceRecorderPhase.Pinned) }

            UiseVoiceRecorderEvent.Listen ->
                ifIn(UiseVoiceRecorderPhase.Paused) { copy(phase = UiseVoiceRecorderPhase.Listening) }

            UiseVoiceRecorderEvent.StopListening ->
                ifIn(UiseVoiceRecorderPhase.Listening) { copy(phase = UiseVoiceRecorderPhase.Paused) }

            is UiseVoiceRecorderEvent.Seek ->
                ifReviewing { copy(playbackMs = (event.fraction.coerceIn(0f, 1f) * elapsedMs).toLong()) }

            is UiseVoiceRecorderEvent.Crop -> ifReviewing { copy(crop = event.range) }

            is UiseVoiceRecorderEvent.CommentChange -> ifReviewing { copy(comment = event.text) }

            is UiseVoiceRecorderEvent.Send -> if (phase == UiseVoiceRecorderPhase.Idle) this else idle()

            UiseVoiceRecorderEvent.TooShortHintShown -> copy(tooShort = false)
        }

    private fun idle() = UiseVoiceRecorderState(minimumCrop = minimumCrop)

    private inline fun ifIn(
        expected: UiseVoiceRecorderPhase,
        next: () -> UiseVoiceRecorderState,
    ) = if (phase == expected) next() else this

    private inline fun ifReviewing(next: () -> UiseVoiceRecorderState) =
        if (phase == UiseVoiceRecorderPhase.Paused || phase == UiseVoiceRecorderPhase.Listening) next() else this

    companion object {
        /** Keeps the state across a recreation: `rememberSaveable(stateSaver = UiseVoiceRecorderState.Saver)`. */
        val Saver: Saver<UiseVoiceRecorderState, Any> =
            listSaver(
                save = {
                    listOf(
                        it.phase.name,
                        it.elapsedMs,
                        ArrayList(it.waveform),
                        it.playbackMs,
                        it.crop.start,
                        it.crop.end,
                        it.minimumCrop,
                        it.comment,
                        it.tooShort,
                    )
                },
                restore = {
                    UiseVoiceRecorderState(
                        phase = UiseVoiceRecorderPhase.valueOf(it[0] as String),
                        elapsedMs = it[1] as Long,
                        waveform = (it[2] as List<*>).map { value -> value as Int },
                        playbackMs = it[3] as Long,
                        crop = UiseCropRange(it[4] as Float, it[5] as Float),
                        minimumCrop = it[6] as Float,
                        comment = it[7] as String,
                        tooShort = it[8] as Boolean,
                    )
                },
            )
    }
}
