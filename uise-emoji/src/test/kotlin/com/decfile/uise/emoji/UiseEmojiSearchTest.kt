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

package com.decfile.uise.emoji

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class UiseEmojiSearchTest {
    private val catalog = testCatalog()

    private fun ids(query: String, set: UiseEmojiSet = UiseEmojiSet.All) = catalog.search(query, set).map { it.iconId }

    @Test
    fun theStartOfAWordIsFoundAndTheCommonEmojiComeFirst() {
        val found = ids("hea")
        assertEquals("heart", found.first())
        val common = catalog.categories().first().emoji.map { it.iconId }.toSet()
        val lastCommon = found.indexOfLast { it in common }
        assertTrue("$found", found.take(lastCommon + 1).all { it in common })
    }

    @Test
    fun theMiddleOfAWordIsNotFound() {
        assertEquals(emptyList<String>(), ids("humbs"))
    }

    @Test
    fun everyWordOfTheQueryHasToMatch() {
        assertEquals("heart", ids("red hea").first())
        assertTrue("blue_heart" !in ids("red heart"))
    }

    @Test
    fun caseAndSurroundingSpaceDoNotMatter() {
        assertEquals(ids("like"), ids("  LIKE "))
        assertEquals("thumbsup", ids("LIKE").first())
    }

    @Test
    fun namesShortcodesAndIconIdsMatch() {
        assertTrue("thumbsup" in ids("+1"))
        assertEquals("open-mouth", ids("open-mouth").single())
        assertTrue(catalog.search("flag france").any { it.text == "🇫🇷" })
    }

    @Test
    fun aBlankOrUnknownQueryFindsNothing() {
        assertEquals(emptyList<String>(), ids(""))
        assertEquals(emptyList<String>(), ids("   "))
        assertEquals(emptyList<String>(), ids("qqqqq"))
    }

    @Test
    fun theReactionSetFindsOnlyThePackWithoutTones() {
        val found = catalog.search("thumbs", UiseEmojiSet.Reactions)
        assertTrue(found.isNotEmpty())
        assertTrue(found.all { it.iconId != null && it.tones.isEmpty() })
        assertEquals(emptyList<UiseEmoji>(), catalog.search("flag france", UiseEmojiSet.Reactions))
        assertEquals(5, catalog.search("thumbs").first().tones.size)
    }
}
