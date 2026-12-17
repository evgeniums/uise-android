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
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class UiseEmojiPickerStateTest {
    private val catalog = testCatalog()

    private fun emoji(text: String) = catalog.byText(text)!!

    @Test
    fun theLatestPickIsFirstAndListedOnce() {
        val state = UiseEmojiPickerState()
        state.pick(emoji("🔥"))
        state.pick(emoji("👍"))
        state.pick(emoji("🔥"))
        assertEquals(listOf("🔥", "👍"), state.recent)
    }

    @Test
    fun theRecentListIsCapped() {
        val state = UiseEmojiPickerState(maxRecent = 3)
        listOf("😀", "😃", "😄", "😁").forEach { state.pick(emoji(it)) }
        assertEquals(listOf("😁", "😄", "😃"), state.recent)
        assertEquals(7, UiseEmojiPickerState().maxRecent)
    }

    @Test
    fun aToneIsRememberedAndTheRecentListHoldsTheBase() {
        val state = UiseEmojiPickerState()
        state.pick(emoji("👍🏿"))
        assertEquals(listOf("👍"), state.recent)
        assertEquals("👍🏿", state.preferred(emoji("👍")).text)

        state.pick(emoji("👍"))
        assertEquals("👍", state.preferred(emoji("👍")).text)
        assertEquals(emptyMap<String, String>(), state.variants)
    }

    @Test
    fun pickingAReactionKeepsTheRememberedTone() {
        val state = UiseEmojiPickerState(variants = mapOf("👍" to "👍🏿"))
        state.pick(catalog.byIconId("thumbsup")!!)
        assertEquals(mapOf("👍" to "👍🏿"), state.variants)
    }

    @Test
    fun aToneThatCannotBeDrawnIsNotUsed() {
        val filtered = catalog.filtered { it != "👍🏿" }
        val state = UiseEmojiPickerState(variants = mapOf("👍" to "👍🏿"))
        assertEquals("👍", state.preferred(filtered.byText("👍")!!).text)
    }

    @Test
    fun theStateComesBackFromItsSnapshot() {
        val state = UiseEmojiPickerState()
        listOf("👍🏿", "🔥", "🤝🏻", "❤️").forEach { state.pick(emoji(it)) }

        val restored = UiseEmojiPickerState.fromSnapshot(state.toSnapshot())

        assertEquals(state.recent, restored.recent)
        assertEquals(state.variants, restored.variants)
    }

    @Test
    fun anEmptyOrBrokenSnapshotGivesAState() {
        assertEquals(emptyList<String>(), UiseEmojiPickerState.fromSnapshot(null).recent)
        assertEquals(emptyList<String>(), UiseEmojiPickerState.fromSnapshot("").recent)
        assertEquals(emptyMap<String, String>(), UiseEmojiPickerState.fromSnapshot("\nlonely").variants)
    }

    @Test
    fun theReactionBarShowsTheRecentOnesBeforeTheBasicOnes() {
        val ids = uiseQuickReactions(listOf("rocket", "heart", "no-such-icon", "rocket"), catalog).map { it.iconId }
        assertEquals(listOf("rocket", "heart", "thumbsup", "joy", "open-mouth", "cry", "pray"), ids)
        assertEquals(BASIC_IDS, uiseQuickReactions(emptyList(), catalog).map { it.iconId })
        assertEquals(listOf("rocket", "thumbsup"), uiseQuickReactions(listOf("rocket"), catalog, 2).map { it.iconId })
    }

    @Test
    fun theReactionBarCanFollowThePickerStateAndMovesAPickedReactionToTheFront() {
        val state = UiseEmojiPickerState()
        assertEquals(BASIC_IDS, uiseQuickReactions(state, catalog).map { it.iconId })

        state.pick(catalog.byIconId("rocket")!!)
        state.pick(catalog.byIconId("pray")!!)

        assertEquals(listOf("pray", "rocket", "thumbsup", "heart", "joy", "open-mouth", "cry"), uiseQuickReactions(state, catalog).map { it.iconId })
    }
}
