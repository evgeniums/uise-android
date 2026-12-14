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

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** How the field lays out its lines, with the real text layout. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w600dp-h800dp-mdpi")
class UiseRichTextLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun layout(
        markdown: String,
        direction: LayoutDirection = LayoutDirection.Ltr,
    ): TextLayoutResult {
        val state = UiseRichTextEditorState(markdown)
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                UiseTheme { UiseRichTextField(state, Modifier.fillMaxWidth().testTag("field")) }
            }
        }
        val results = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithTag("field").fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(results)
        return results.single()
    }

    private fun assertOneLineEach(
        markdown: String,
        lines: Int,
    ) {
        val result = layout(markdown)
        assertEquals("lines of $markdown", lines, result.lineCount)
        // Every line as high as the first: no empty line drawn after an indented one.
        val height = result.getLineBottom(0) - result.getLineTop(0)
        for (line in 1 until result.lineCount) {
            assertEquals("line $line of $markdown", height, result.getLineBottom(line) - result.getLineTop(line), 0.5f)
        }
    }

    @Test
    fun `list items take one line each`() = assertOneLineEach("- one\n- two\n  - nested", 3)

    @Test
    fun `numbered items take one line each`() = assertOneLineEach("1. one\n2. two\n3. three", 3)

    @Test
    fun `quote lines take one line each`() = assertOneLineEach("> one\n> two", 2)

    // The blank lines between blocks are written by the writer: the editor holds none.
    @Test
    fun `a list between paragraphs adds no line`() = assertOneLineEach("before\n\n- one\n- two\n\nafter", 4)

    @Test
    fun `an empty line between an indented line and a paragraph is one line`() = assertOneLineEach("> quote\n\n\u200B\n\nafter", 3)

    @Test
    fun `a block of code and a table take one line each`() = assertOneLineEach("```\nfun a() {\n}\n```\n\n| A |\n|---|\n| 1 |", 7)

    @Test
    fun `code runs left to right and text in its own direction in a right-to-left layout`() {
        val result = layout("\u05e9\u05dc\u05d5\u05dd\n\n```\n}\n```\n\nhello", LayoutDirection.Rtl)
        val text = result.layoutInput.text.text
        assertEquals(ResolvedTextDirection.Rtl, result.getParagraphDirection(0))
        assertEquals(ResolvedTextDirection.Ltr, result.getParagraphDirection(text.indexOf('}')))
        assertEquals(ResolvedTextDirection.Ltr, result.getParagraphDirection(text.indexOf("hello")))
    }
}
