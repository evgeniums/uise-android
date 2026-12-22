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
import org.junit.Assert.assertTrue
import org.junit.Test

class AvatarTextTest {
    @Test
    fun initialsOfTwoWordsAreTheFirstLettersOfFirstAndLastWord() {
        assertEquals("AP", avatarInitials("Anna Petrova"))
        assertEquals("CL", avatarInitials("Chen Wei Ling"))
        assertEquals("ДИ", avatarInitials("дмитрий иванов"))
    }

    @Test
    fun singleWordGivesOneInitial() {
        assertEquals("B", avatarInitials("bob"))
    }

    @Test
    fun blankNameGivesQuestionMark() {
        assertEquals("?", avatarInitials(""))
        assertEquals("?", avatarInitials("   "))
    }

    @Test
    fun outerAndRepeatedSpacesAreIgnored() {
        assertEquals("AP", avatarInitials("  Anna    Petrova  "))
    }

    @Test
    fun partsWithoutLetterOrDigitAreNotWords() {
        assertEquals("OT", avatarInitials("One - Two"))
        assertEquals("O", avatarInitials("One -"))
        assertEquals("C", avatarInitials("& Co"))
        assertEquals("E", avatarInitials("😀 Emoji"))
    }

    @Test
    fun initialIsTheFirstLetterOrDigitOfTheWord() {
        assertEquals("AB", avatarInitials("(Alice) Bob"))
        assertEquals("T4", avatarInitials("Team 42"))
        assertEquals("2T", avatarInitials("2024 Trip"))
    }

    @Test
    fun nameWithoutAnyWordGivesItsFirstSymbol() {
        assertEquals("-", avatarInitials("- -"))
        assertEquals("😀", avatarInitials("😀"))
        assertEquals("😀", avatarInitials(" 😀 😀 "))
    }

    @Test
    fun symbolOutsideBmpIsNotCutInHalf() {
        assertEquals("𝐀B", avatarInitials("𝐀lpha Beta"))
    }

    @Test
    fun colourIndexIsStableAndInRange() {
        val first = avatarColorIndex("Anna Petrova", 8)
        assertEquals(first, avatarColorIndex("Anna Petrova", 8))
        assertEquals(first, avatarColorIndex("  anna petrova ", 8))
        listOf("", "a", "Bob", "Дмитрий", "😀").forEach {
            assertTrue(avatarColorIndex(it, 8) in 0 until 8)
        }
    }
}
