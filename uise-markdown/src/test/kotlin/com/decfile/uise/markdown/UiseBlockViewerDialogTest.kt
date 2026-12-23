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

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xxhdpi")
class UiseBlockViewerDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var block: UiseMarkdownBlock? by mutableStateOf(null)
    private val links = mutableListOf<String>()

    private fun show(text: String) {
        block = uiseParseMarkdown(text).blocks.first()
        composeRule.setContent {
            UiseTheme(darkTheme = false) { block?.let { UiseBlockViewerDialog(it, { block = null }, { url -> links += url }) } }
        }
    }

    private fun clip() =
        ApplicationProvider.getApplicationContext<Context>().getSystemService(ClipboardManager::class.java)!!
            .primaryClip!!.getItemAt(0).text.toString()

    @Test
    fun backAndTheCloseButtonCloseIt() {
        show("```\ncode\n```")
        composeRule.onNodeWithText("Code").assertExists()
        Espresso.pressBack()
        composeRule.waitForIdle()
        assertEquals(null, block)

        block = UiseMarkdownBlock.Code("other", "kotlin")
        composeRule.onNodeWithText("kotlin").assertExists()
        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.waitForIdle()
        assertEquals(null, block)
    }

    @Test
    fun copyTakesTheCodeAsItIs() {
        show("```\n\tone\ntwo\n```")
        composeRule.onNodeWithContentDescription("Copy code").performClick()
        composeRule.waitForIdle()
        assertEquals("\tone\ntwo", clip())
    }

    @Test
    fun copyTakesTheTableAndALinkInItOpens() {
        show("| A | B |\n|---|---|\n| 1 | [link](https://example.com) |")
        composeRule.onNodeWithContentDescription("Wrap lines").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Copy table").performClick()
        composeRule.waitForIdle()
        assertEquals("A\tB\n1\tlink", clip())

        composeRule.onNodeWithText("link").performFirstLinkClick()
        assertEquals(listOf("https://example.com"), links)
    }

    @Test
    fun wrapBreaksLongLinesAndIsKeptWhenTheScreenIsMadeAgain() {
        val restoration = StateRestorationTester(composeRule)
        val code = UiseMarkdownBlock.Code("short\n" + "word ".repeat(60) + "\nlast")
        restoration.setContent { UiseTheme(darkTheme = false) { UiseBlockViewerDialog(code, {}, {}) } }
        fun top(text: String) = composeRule.onNodeWithText(text, substring = true).getUnclippedBoundsInRoot().top
        // From the top of a row to the top of the next one: the line break that ends a row takes no height.
        val line = top("word word") - top("short")
        assertTrue("$line", line < 40.dp)
        assertEquals(line.value, (top("last") - top("word word")).value, 1f)

        composeRule.onNodeWithContentDescription("Wrap lines").assertIsOff().performClick()
        assertTrue(top("last") - top("word word") > line * 3)

        restoration.emulateSavedInstanceStateRestore()
        composeRule.onNodeWithContentDescription("Wrap lines").assertIsOn()
    }

    @Test
    fun aLargeFileGetsItsColoursAndScrollsToItsEnd() {
        val lines = 40_000
        show("```\nx\n```")
        block = UiseMarkdownBlock.Code((1..lines).joinToString("\n") { "val number$it = $it // a comment of the line" }, "kotlin")
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(lines - 1)
        composeRule.onNodeWithText("number$lines", substring = true).assertExists()
    }
}
