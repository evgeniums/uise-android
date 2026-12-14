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

import androidx.compose.runtime.saveable.SaverScope
import com.decfile.uise.components.UiseCropRange
import com.decfile.uise.voice.UiseVoiceRecorderEvent.Cancel
import com.decfile.uise.voice.UiseVoiceRecorderEvent.CommentChange
import com.decfile.uise.voice.UiseVoiceRecorderEvent.Crop
import com.decfile.uise.voice.UiseVoiceRecorderEvent.Listen
import com.decfile.uise.voice.UiseVoiceRecorderEvent.Lock
import com.decfile.uise.voice.UiseVoiceRecorderEvent.Pause
import com.decfile.uise.voice.UiseVoiceRecorderEvent.Resume
import com.decfile.uise.voice.UiseVoiceRecorderEvent.Seek
import com.decfile.uise.voice.UiseVoiceRecorderEvent.Send
import com.decfile.uise.voice.UiseVoiceRecorderEvent.Start
import com.decfile.uise.voice.UiseVoiceRecorderEvent.StopListening
import com.decfile.uise.voice.UiseVoiceRecorderEvent.TooShortHintShown
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Held
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Idle
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Listening
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Paused
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Pinned
import org.junit.Assert.assertEquals
import org.junit.Test

class UiseVoiceRecorderStateTest {
    private val recorded =
        UiseVoiceRecorderState(
            phase = Paused,
            elapsedMs = 8000,
            waveform = listOf(1, 2, 3),
            playbackMs = 1000,
            crop = UiseCropRange(0.25f, 0.75f),
            minimumCrop = 0.125f,
            comment = "listen",
        )

    /** The phases an event leads to, from each phase in order. Null where the event does not apply. */
    private fun assertMoves(
        event: UiseVoiceRecorderEvent,
        fromIdle: UiseVoiceRecorderPhase? = null,
        fromHeld: UiseVoiceRecorderPhase? = null,
        fromPinned: UiseVoiceRecorderPhase? = null,
        fromPaused: UiseVoiceRecorderPhase? = null,
        fromListening: UiseVoiceRecorderPhase? = null,
    ) {
        val expected = listOf(fromIdle, fromHeld, fromPinned, fromPaused, fromListening)
        UiseVoiceRecorderPhase.entries.zip(expected).forEach { (from, to) ->
            val state = recorded.copy(phase = from)
            val next = state.reduce(event)
            if (to == null) {
                assertEquals("$event in $from changes nothing", state, next)
            } else {
                assertEquals("$event in $from", to, next.phase)
            }
        }
    }

    @Test
    fun everyMoveOfEveryPhase() {
        assertMoves(Start(locked = false), fromIdle = Held)
        assertMoves(Start(locked = true), fromIdle = Pinned)
        assertMoves(Lock, fromHeld = Pinned)
        assertMoves(Cancel, fromHeld = Idle, fromPinned = Idle, fromPaused = Idle, fromListening = Idle)
        assertMoves(Pause, fromPinned = Paused)
        assertMoves(Resume, fromPaused = Pinned)
        assertMoves(Listen, fromPaused = Listening)
        assertMoves(StopListening, fromListening = Paused)
        assertMoves(Send("", UiseCropRange.Full), fromHeld = Idle, fromPinned = Idle, fromPaused = Idle, fromListening = Idle)
    }

    @Test
    fun eachRecordingStartsFromScratch() {
        val next = recorded.copy(phase = Idle, tooShort = true).reduce(Start(locked = false))
        assertEquals(UiseVoiceRecorderState(phase = Held, minimumCrop = 0.125f), next)
    }

    @Test
    fun aPauseShowsTheWholeRecordingFromItsStart() {
        val next = recorded.copy(phase = Pinned).reduce(Pause)
        assertEquals(UiseCropRange.Full, next.crop)
        assertEquals(0L, next.playbackMs)
        assertEquals("listen", next.comment)
    }

    @Test
    fun seekCutAndCommentApplyWhileReviewing() {
        for (phase in listOf(Paused, Listening)) {
            val state = recorded.copy(phase = phase)
            assertEquals(4000L, state.reduce(Seek(0.5f)).playbackMs)
            assertEquals(8000L, state.reduce(Seek(2f)).playbackMs)
            assertEquals(UiseCropRange(0f, 0.5f), state.reduce(Crop(UiseCropRange(0f, 0.5f))).crop)
            assertEquals("hi", state.reduce(CommentChange("hi")).comment)
        }
        for (phase in listOf(Idle, Held, Pinned)) {
            val state = recorded.copy(phase = phase)
            assertEquals(state, state.reduce(Seek(0.5f)))
            assertEquals(state, state.reduce(Crop(UiseCropRange(0f, 0.5f))))
            assertEquals(state, state.reduce(CommentChange("hi")))
        }
    }

    @Test
    fun theTooShortHintIsCleared() {
        assertEquals(false, UiseVoiceRecorderState(tooShort = true).reduce(TooShortHintShown).tooShort)
    }

    @Test
    fun theSaverKeepsEverything() {
        val state = recorded.copy(tooShort = true)
        val saved = with(UiseVoiceRecorderState.Saver) { SaverScope { true }.save(state) }!!
        assertEquals(state, UiseVoiceRecorderState.Saver.restore(saved))
    }
}
