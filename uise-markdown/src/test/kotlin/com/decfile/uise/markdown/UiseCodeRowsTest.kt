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

import com.decfile.uise.markdown.syntax.UiseSyntaxColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UiseCodeRowsTest {
    private fun texts(code: String) = codeRows(code).map { it.text }

    @Test
    fun everyLineIsARow() {
        assertEquals(listOf("a", "", "b", ""), texts("a\n\r\nb\r\n"))
        assertEquals(listOf(""), texts(""))
        assertEquals(listOf(true, false), codeRows("a\nb").map { it.endsLine })
    }

    @Test
    fun tabsReachTheNextStop() {
        assertEquals(listOf("    a", "ab  c", "abcd    e"), texts("\ta\nab\tc\nabcd\te"))
    }

    @Test
    fun aVeryLongLineIsCutButNotInsideACharacter() {
        val line = "x".repeat(MAX_CODE_ROW_CHARS - 1) + "😀" + "y".repeat(MAX_CODE_ROW_CHARS)
        val rows = codeRows("$line\nend")

        assertEquals("$line\nend", rows.joinToString("") { it.text + if (it.endsLine) "\n" else "" })
        assertTrue(rows.all { it.text.length <= MAX_CODE_ROW_CHARS && !it.text.last().isHighSurrogate() })
        assertEquals(listOf(false, false, true, false), rows.map { it.endsLine })
    }

    @Test
    fun theRowsTogetherAreTheCodeAndACommentGoesOnInTheNextRow() {
        val texts = codeRowTexts(codeRows("/* a\nb */ val x"), "kotlin", UiseSyntaxColors.Light)

        assertEquals("/* a\nb */ val x", texts.joinToString("") { it.text })
        assertEquals(UiseSyntaxColors.Light.comment, texts[1].spanStyles.first().item.color)
        assertEquals(0 to 4, texts[1].spanStyles.first().let { it.start to it.end })
    }

    @Test
    fun codeWithoutALanguageIsPlain() {
        assertTrue(codeRowTexts(codeRows("val x = 1"), null, UiseSyntaxColors.Light).single().spanStyles.isEmpty())
    }
}
