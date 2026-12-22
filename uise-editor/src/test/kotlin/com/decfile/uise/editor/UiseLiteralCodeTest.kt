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

package com.decfile.uise.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private fun spans(line: String) = uiseLiteralCodeSpans(line).map { Triple(it.start, it.end, it.ticks) }

private fun md(
    text: String,
    spans: List<UiseRichSpan> = emptyList(),
    lines: List<UiseLineFormat> = emptyList(),
) = uiseWriteMarkdown(UiseRichText(text, spans, lines), "app-mention")

/** Inline code typed as backticks in the Formatted mode, as the desktop's `literalCodeSpans` finds it. */
class UiseLiteralCodeTest {
    @Test
    fun `a run opens a span and the next run of the same length closes it`() {
        assertEquals(listOf(Triple(4, 11, 1)), spans("use `npm i` now"))
        assertEquals(listOf(Triple(0, 3, 1), Triple(8, 11, 1)), spans("`a` and `b`"))
        // A longer run lets the code hold a single backtick.
        assertEquals(listOf(Triple(0, 7, 2)), spans("``a`b``"))
    }

    @Test
    fun `a run nothing closes, an empty span and one of spaces are text`() {
        assertEquals(emptyList<Triple<Int, Int, Int>>(), spans("a ` b"))
        assertEquals(emptyList<Triple<Int, Int, Int>>(), spans("a `` b"))
        assertEquals(emptyList<Triple<Int, Int, Int>>(), spans("a ` ` b"))
        // The closing run of an empty span may open the next one.
        assertEquals(listOf(Triple(2, 5, 1)), spans("` `a`"))
    }

    @Test
    fun `a span is written as code and its text is not escaped`() {
        assertEquals("use `npm i` now", md("use `npm i` now"))
        assertEquals("`a*b_c`", md("`a*b_c`"))
        assertEquals("`a` and `b`", md("`a` and `b`"))
        assertEquals("``a`b``", md("``a`b``"))
    }

    @Test
    fun `other styles move with the text`() {
        // "x" is bold, and so is the code's neighbour: the offsets are those of the typed text.
        val text = "x `y` z"
        assertEquals("**x** `y` z", md(text, listOf(UiseRichSpan(UiseRichStyle.Bold, 0, 1))))
        assertEquals("x `y` **z**", md(text, listOf(UiseRichSpan(UiseRichStyle.Bold, 6, 7))))
    }

    @Test
    fun `an unclosed backtick stays text and is escaped as before`() {
        assertEquals("a \\` b", md("a ` b"))
    }

    @Test
    fun `backticks in a block of code, or in a link, are left alone`() {
        assertEquals("```\nx = `y`\n```", md("```\nx = `y`\n```"))
        val link = md("`a`", listOf(UiseRichSpan(UiseRichStyle.Link("https://e.x"), 0, 3)))
        assertFalse(link, link.startsWith("`"))
    }

    @Test
    fun `typing a span is applied formatting, a lone backtick is not`() {
        assertTrue(hasAppliedFormatting(UiseRichText("use `npm i` now")))
        assertFalse(hasAppliedFormatting(UiseRichText("a ` b")))
        assertFalse(hasAppliedFormatting(UiseRichText("a `` b")))
        // Inside a closed fence it is the code's own text, and the fence alone is what is applied.
        assertTrue(uiseLiteralCodeOf(UiseRichText("```\n`x`\n```")).isEmpty())
    }

    @Test
    fun `the plain mode and the escape of a text keep the backticks as they are`() {
        assertEquals("use \\`npm i\\` now", uiseEscapeMarkdown("use `npm i` now"))
    }

    @Test
    fun `what is written reads back as code`() {
        val loaded = uiseRichTextFromMarkdown(md("use `npm i` now"), "app-mention")
        assertEquals("use npm i now", loaded.text)
        assertEquals(listOf(UiseRichSpan(UiseRichStyle.Code, 4, 9)), loaded.spans)
    }
}
