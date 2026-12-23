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

package com.decfile.uise.markdown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiseCodeFindTest {
    private fun places(matches: UiseCodeMatches) = matches.matches.map { parts -> parts.map { Triple(it.row, it.start, it.end) } }

    @Test
    fun caseIsNotLookedAtAndMatchesDoNotOverlap() {
        val found = uiseFindInCode("Aaaa\nbAAb", "aa")

        assertEquals(listOf(listOf(Triple(0, 0, 2)), listOf(Triple(0, 2, 4)), listOf(Triple(1, 1, 3))), places(found))
        assertFalse(found.limited)
    }

    @Test
    fun aMatchGoesOnToTheNextRowOfALongLine() {
        val code = "x".repeat(MAX_CODE_ROW_CHARS - 2) + "needle"

        assertEquals(
            listOf(listOf(Triple(0, MAX_CODE_ROW_CHARS - 2, MAX_CODE_ROW_CHARS), Triple(1, 0, 4))),
            places(uiseFindInCode(code, "needle")),
        )
    }

    @Test
    fun aTabIsTheSpacesThatAreShown() {
        assertEquals(listOf(listOf(Triple(0, 4, 5))), places(uiseFindInCode("\ta", "a")))
    }

    @Test
    fun noMoreThanTheLimitIsTaken() {
        val found = uiseFindInCode("aaaaa", "a", limit = 3)

        assertEquals(3, found.count)
        assertTrue(found.limited)
        assertFalse(uiseFindInCode("aaa", "a", limit = 3).limited)
    }

    @Test
    fun anEmptyQueryFindsNothing() {
        assertEquals(0, uiseFindInCode("abc", "").count)
    }
}
