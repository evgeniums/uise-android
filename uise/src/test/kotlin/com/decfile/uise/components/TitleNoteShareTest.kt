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

class TitleNoteShareTest {
    @Test
    fun whatFitsIsDrawnWhole() {
        assertEquals(40, noteShare(available = 100, title = 50, note = 40))
        assertEquals(50, noteShare(available = 100, title = 50, note = 50))
    }

    @Test
    fun aLongNoteLeavesTheTitleItsHalf() {
        // Both are long: neither pushes the other out.
        assertEquals(50, noteShare(available = 100, title = 300, note = 300))
        assertEquals(50, noteShare(available = 100, title = 70, note = 300))
    }

    @Test
    fun aShortTitleLeavesTheRestToTheNote() {
        assertEquals(80, noteShare(available = 100, title = 20, note = 300))
    }

    @Test
    fun aLongTitleKeepsAShortNoteWhole() {
        assertEquals(30, noteShare(available = 100, title = 300, note = 30))
    }

    @Test
    fun theNoteNeverTakesMoreThanItNeeds() {
        assertEquals(10, noteShare(available = 100, title = 95, note = 10))
    }
}
