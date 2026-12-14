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

package com.decfile.uise.components

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class UiseAudioTimeTest {
    @Test
    fun formatsMinutesAndHours() {
        assertEquals("0:00", UiseAudioTime.format(0))
        assertEquals("0:00", UiseAudioTime.format(-500))
        assertEquals("0:59", UiseAudioTime.format(59_999))
        assertEquals("1:00", UiseAudioTime.format(60_000))
        assertEquals("59:59", UiseAudioTime.format(3_599_000))
        assertEquals("1:00:00", UiseAudioTime.format(3_600_000))
        assertEquals("2:05:09", UiseAudioTime.format(7_509_000))
    }

    @Test
    fun maskTakesTheWidestDigitAndKeepsTheRest() {
        val mask = UiseAudioTime.widestMask("1:02:34") { if (it == '4') 9f else 5f }
        assertEquals("4:44:44", mask)
    }

    @Test
    fun speedsAreTheSixOfThePlayer() {
        assertEquals(listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f), UiseAudioPlayerDefaults.Speeds)
        assertEquals(
            listOf("0.5", "0.75", "1", "1.25", "1.5", "2"),
            UiseAudioPlayerDefaults.Speeds.map { formatSpeed(it, Locale.US) },
        )
        assertEquals("1,5", formatSpeed(1.5f, Locale.GERMANY))
    }
}
