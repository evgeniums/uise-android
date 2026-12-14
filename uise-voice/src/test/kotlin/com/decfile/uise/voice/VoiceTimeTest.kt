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

import com.decfile.uise.components.UiseCropRange
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Listening
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Paused
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Pinned
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class VoiceTimeTest {
    private fun format(millis: Long) = VoiceTime.format(millis, Locale.ROOT)

    @Test
    fun tenthsAreCutOffNotRounded() {
        assertEquals("0:00.0", format(0))
        assertEquals("0:00.0", format(-5))
        assertEquals("0:09.9", format(9_999))
        assertEquals("1:12.3", format(72_300))
        assertEquals("59:59.9", format(3_599_999))
        assertEquals("1:00:00.0", format(3_600_000))
    }

    private val state =
        UiseVoiceRecorderState(Paused, elapsedMs = 8_000, crop = UiseCropRange(0.25f, 0.75f), playbackMs = 3_000)

    @Test
    fun aPausedRecordingShowsTheKeptPart() {
        assertEquals(4_000, VoiceTime.keptMillis(state))
        assertEquals(4_000, VoiceTime.keptMillis(state.copy(phase = Listening)))
    }

    @Test
    fun whileRecordingAllOfItCounts() {
        assertEquals(8_000, VoiceTime.keptMillis(state.copy(phase = Pinned)))
    }

    @Test
    fun thePositionCountsFromTheStartOfTheKeptPartAndStaysInIt() {
        assertEquals(1_000, VoiceTime.positionMillis(state))
        assertEquals(0, VoiceTime.positionMillis(state.copy(playbackMs = 500)))
        assertEquals(4_000, VoiceTime.positionMillis(state.copy(playbackMs = 7_000)))
    }
}
