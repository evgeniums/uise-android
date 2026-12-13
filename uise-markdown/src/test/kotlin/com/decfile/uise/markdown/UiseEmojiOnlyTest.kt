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
import org.junit.Test

private const val THUMB = "\uD83D\uDC4D"
private const val FIRE = "\uD83D\uDD25"
private const val PRAY = "\uD83D\uDE4F"
private const val HEART = "\u2764\uFE0F"

private fun large(text: String, format: UiseTextFormat = UiseTextFormat.Plain) =
    uiseParseMarkdown(text, format).emojiOnly

class UiseEmojiOnlyTest {
    @Test
    fun oneToThreeEmojiAreLarge() {
        for (format in UiseTextFormat.entries) {
            assertEquals(listOf(THUMB), large(THUMB, format))
            assertEquals(listOf(FIRE, PRAY, THUMB), large("$FIRE $PRAY $THUMB", format))
            assertEquals(listOf(THUMB, THUMB), large(THUMB + THUMB, format))
            assertEquals(listOf(HEART), large(HEART, format))
            assertEquals(listOf(THUMB), large("   $THUMB\n", format))
        }
        assertEquals(listOf(THUMB), large("\u00A0$THUMB\u00A0"))
    }

    @Test
    fun theSelectorIsAddedWhereItIsNeeded() {
        assertEquals(listOf(HEART), large("\u2764"))
        assertEquals(listOf("\u00A9\uFE0F"), large("\u00A9\uFE0E"))
        assertEquals(listOf(THUMB), large("$THUMB\uFE0F"))
    }

    @Test
    fun anythingElseIsNot() {
        val others =
            listOf(
                THUMB + PRAY + FIRE + THUMB,
                "hi $THUMB",
                "$THUMB\n$FIRE",
                // Family, skin tone, flag, keycap.
                "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67",
                "$THUMB\uD83C\uDFFD",
                "\uD83C\uDDEB\uD83C\uDDF7",
                "1\uFE0F\u20E3",
                "5",
                "#",
                "*",
                "",
                "   ",
                "\uFE0F",
            )
        for (text in others) {
            for (format in UiseTextFormat.entries) assertEquals(text, emptyList<String>(), large(text, format))
        }
    }

    @Test
    fun formattingDoesNotCount() {
        assertEquals(listOf(THUMB), large("**$THUMB**", UiseTextFormat.Markdown))
        assertEquals(emptyList<String>(), large("**$THUMB**"))
        assertEquals(listOf(THUMB), large("![$THUMB](pack:thumbsup)", UiseTextFormat.Markdown))
    }

    @Test
    fun structureCodeAndLinksStaySmall() {
        val others =
            listOf(
                "# $THUMB",
                "- $THUMB",
                "> $THUMB",
                "`$THUMB`",
                "```\n$THUMB\n```",
                "[$THUMB](https://example.com)",
                "$THUMB\n\n$FIRE",
                "|$THUMB|\n|-|",
            )
        for (text in others) assertEquals(text, emptyList<String>(), large(text, UiseTextFormat.Markdown))
    }
}
