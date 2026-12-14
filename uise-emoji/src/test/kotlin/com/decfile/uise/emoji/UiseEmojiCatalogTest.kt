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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class UiseEmojiCatalogTest {
    private val catalog = testCatalog()

    private fun emojiOf(set: UiseEmojiSet) =
        catalog.categories(set).filter { it.id != UiseEmojiCategoryId.Common }.flatMap { it.emoji }

    @Test
    fun theTableIsRead() {
        assertEquals("18.0", catalog.unicodeVersion)
        assertEquals(UiseEmojiCategoryId.entries, catalog.categories().map { it.id })
        assertTrue(emojiOf(UiseEmojiSet.All).size > 1900)
        val emoji = emojiOf(UiseEmojiSet.All)
        assertEquals("an emoji is listed twice", emoji.size, emoji.map { it.base }.distinct().size)
    }

    @Test
    fun theReactionsAreTheDesktopPack() {
        val reactions = emojiOf(UiseEmojiSet.Reactions)
        assertEquals(1374, reactions.size)
        assertEquals(1374, reactions.mapNotNull { it.iconId }.distinct().size)
        for (emoji in reactions) {
            assertTrue(emoji.name, emoji.tones.isEmpty())
            // One code point each: no flags of two letters, no sequences of several emoji.
            val points = emoji.text.replace("\uFE0F", "").let { it.codePointCount(0, it.length) }
            assertEquals(emoji.name, 1, points)
        }
    }

    @Test
    fun theCommonAndBasicEmojiKeepTheirOrder() {
        val common = catalog.categories().first { it.id == UiseEmojiCategoryId.Common }.emoji
        assertEquals(54, common.size)
        assertEquals(BASIC_IDS, common.take(7).map { it.iconId })
        assertEquals(BASIC_IDS, catalog.defaultReactions.map { it.iconId })
    }

    @Test
    fun everyIconIdAndTextFindsItsEmoji() {
        for (emoji in emojiOf(UiseEmojiSet.Reactions)) {
            assertEquals(emoji, catalog.byIconId(emoji.iconId!!))
            assertEquals(emoji.name, emoji.base, catalog.byText(emoji.text)!!.base)
        }
        assertNull(catalog.byIconId("no-such-icon"))
        assertNull(catalog.byText("a"))
    }

    @Test
    fun aTextIsFoundWithOrWithoutVariationSelectors() {
        assertEquals("heart", catalog.byText("❤")!!.iconId)
        assertEquals("heart", catalog.byText("❤\uFE0F")!!.iconId)
    }

    @Test
    fun aToneVariantIsFoundAsItself() {
        val dark = catalog.byText("👍🏿")!!
        assertEquals("👍🏿", dark.text)
        assertEquals("👍", dark.base)
        assertEquals("thumbsup", dark.iconId)
    }

    @Test
    fun aVariantHasOneToneForEveryPerson() {
        for (text in listOf("👍", "🤝", "🧑‍🤝‍🧑", "👫")) {
            val tones = catalog.byText(text)!!.tones
            assertEquals(text, 5, tones.size)
            tones.forEachIndexed { index, variant ->
                val present = TONE_MODIFIERS.filter { it in variant }
                assertEquals(variant, listOf(TONE_MODIFIERS[index]), present)
            }
        }
        assertNull("a mixed pair is not offered", catalog.byText("🫱🏻‍🫲🏿"))
    }

    @Test
    fun whatCannotBeDrawnIsLeftOut() {
        val darkHandshake = "🤝🏿"
        val filtered = catalog.filtered { it != "👍" && it != darkHandshake }

        assertNull(filtered.byIconId("thumbsup"))
        assertEquals(BASIC_IDS - "thumbsup", filtered.defaultReactions.map { it.iconId })
        assertEquals(4, filtered.byText("🤝")!!.tones.size)
        assertNull(filtered.byText(darkHandshake))
        assertEquals(53, filtered.categories().first().emoji.size)
        assertTrue(filtered.search("thumbs").none { it.base == "👍" })
        assertNotNull("the catalog it was made from is unchanged", catalog.byIconId("thumbsup"))
    }
}
