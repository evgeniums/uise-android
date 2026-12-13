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

class LetterIndexTest {
    @Test
    fun positionPicksTheLetterUnderIt() {
        assertEquals(0, letterIndexAt(0f, 100f, 4))
        assertEquals(0, letterIndexAt(24.9f, 100f, 4))
        assertEquals(1, letterIndexAt(25f, 100f, 4))
        assertEquals(3, letterIndexAt(99f, 100f, 4))
    }

    @Test
    fun positionOutsideTheColumnIsClamped() {
        assertEquals(0, letterIndexAt(-50f, 100f, 4))
        assertEquals(3, letterIndexAt(100f, 100f, 4))
        assertEquals(3, letterIndexAt(500f, 100f, 4))
    }

    @Test
    fun nothingToPickGivesMinusOne() {
        assertEquals(-1, letterIndexAt(10f, 100f, 0))
        assertEquals(-1, letterIndexAt(10f, 0f, 4))
    }

    @Test
    fun everyLetterIsShownWhenThereIsRoom() {
        assertEquals(listOf(0, 1, 2), indexSlots(3, 3))
        assertEquals(listOf(0, 1, 2), indexSlots(3, 20))
    }

    @Test
    fun tooLittleRoomShowsDotsBetweenLettersAndKeepsBothEnds() {
        assertEquals(listOf(0, null, 6, null, 12, null, 18, null, 25), indexSlots(26, 9))
        assertEquals(listOf(0, null, 6, null, 12, null, 18, null, 25), indexSlots(26, 10))
        assertEquals(listOf(0, null, 25), indexSlots(26, 3))
    }

    @Test
    fun aSlotOrTwoShowsTheFirstLetter() {
        assertEquals(listOf(0), indexSlots(26, 2))
        assertEquals(listOf(0), indexSlots(26, 1))
        assertEquals(listOf(0), indexSlots(26, 0))
        assertEquals(emptyList<Int?>(), indexSlots(0, 5))
    }
}
