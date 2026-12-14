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

package com.decfile.uise.image

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UiseStripRangeTest {
    private fun items(vararg groups: String?) = groups.mapIndexed { i, group -> UiseViewerItem(i, 10, 10, groupId = group) }

    @Test
    fun anAlbumIsTheRunOfTheSameGroup() {
        val items = items("a", "a", "b", "b", "b", null, "a")
        assertEquals(2..4, uiseStripRange(items, 3, UiseViewerStripScope.Album))
        assertEquals(0..1, uiseStripRange(items, 0, UiseViewerStripScope.Album))
    }

    @Test
    fun aPictureWithoutAGroupOrAloneInItHasNoStrip() {
        val items = items("a", "a", "b", null, "", "a")
        assertNull(uiseStripRange(items, 2, UiseViewerStripScope.Album))
        assertNull(uiseStripRange(items, 3, UiseViewerStripScope.Album))
        assertNull(uiseStripRange(items, 4, UiseViewerStripScope.Album))
    }

    @Test
    fun theContinuousStripHoldsTwelveOnEachSide() {
        val items = items(*arrayOfNulls(40))
        assertEquals(8..32, uiseStripRange(items, 20, UiseViewerStripScope.Continuous))
        assertEquals(0..12, uiseStripRange(items, 0, UiseViewerStripScope.Continuous))
        assertEquals(27..39, uiseStripRange(items, 39, UiseViewerStripScope.Continuous))
    }

    @Test
    fun noStripWithoutAPictureOnScreen() {
        assertNull(uiseStripRange(items("a"), 0, UiseViewerStripScope.Continuous))
        assertNull(uiseStripRange(items("a", "a"), -1, UiseViewerStripScope.Album))
        assertNull(uiseStripRange(items("a", "a"), 0, UiseViewerStripScope.None))
    }
}
