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

import com.decfile.uise.voice.UiseVoiceRecorderPhase.Held
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Idle
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Paused
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Pinned
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiseVoiceDiscardStateTest {
    private val events = mutableListOf<UiseVoiceRecorderEvent>()
    private val cancel = listOf<UiseVoiceRecorderEvent>(UiseVoiceRecorderEvent.Cancel)

    private fun request(
        phase: UiseVoiceRecorderPhase,
        elapsedMs: Long,
        confirmAfterMs: Long = 5_000,
    ): UiseVoiceDiscardState {
        val discard = UiseVoiceDiscardState(confirmAfterMs)
        discard.request(UiseVoiceRecorderState(phase, elapsedMs)) { events += it }
        return discard
    }

    @Test
    fun aShortRecordingIsDiscardedAtOnce() {
        assertFalse(request(Pinned, 4_999).isAsking)
        assertEquals(cancel, events)
    }

    @Test
    fun aLongOneIsAskedAbout() {
        assertTrue(request(Paused, 5_000).isAsking)
        assertEquals(emptyList<UiseVoiceRecorderEvent>(), events)
    }

    @Test
    fun zeroNeverAsks() {
        assertFalse(request(Pinned, 60_000, confirmAfterMs = 0).isAsking)
        assertEquals(cancel, events)
    }

    @Test
    fun nothingHappensWhileIdleOrHeld() {
        assertFalse(request(Idle, 0).isAsking)
        assertFalse(request(Held, 60_000).isAsking)
        assertEquals(emptyList<UiseVoiceRecorderEvent>(), events)
    }
}
