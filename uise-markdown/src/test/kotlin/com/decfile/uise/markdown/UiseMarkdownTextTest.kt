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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.click
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.percentOffset
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val TAG = "markdown"

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xxhdpi")
class UiseMarkdownTextTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var shown: (@Composable () -> Unit)? by mutableStateOf(null)
    private var fontScale by mutableFloatStateOf(1f)

    /** Shows [content]; a test can call it again, the rule sets its content once. */
    private fun show(scale: Float = 1f, content: @Composable () -> Unit) {
        val first = shown == null
        fontScale = scale
        shown = content
        if (first) {
            composeRule.setContent {
                val base = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                    UiseTheme(darkTheme = false) { shown?.invoke() }
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun aTappedLinkGivesItsUrl() {
        val tapped = mutableListOf<String>()
        show { UiseMarkdownText("See [the example](https://example.com/a_b) now", onLinkClick = { tapped += it }) }
        composeRule.onNodeWithText("See the example now").performFirstLinkClick()
        composeRule.runOnIdle { assertEquals(listOf("https://example.com/a_b"), tapped) }
    }

    @Test
    fun aTapOnInlineCodeGivesItsText() {
        val copied = mutableListOf<String>()
        show { UiseMarkdownText("Run `npm i` now", onLinkClick = {}, onCodeClick = { copied += it }) }
        composeRule.onNodeWithText("Run npm i now").performFirstLinkClick()
        composeRule.runOnIdle { assertEquals(listOf("npm i"), copied) }
    }

    @Test
    fun inlineCodeInALinkFollowsTheLinkAndCopiesNothing() {
        val tapped = mutableListOf<String>()
        val copied = mutableListOf<String>()
        show {
            UiseMarkdownText(
                "See [`docs`](https://example.com/docs) now",
                onLinkClick = { tapped += it },
                onCodeClick = { copied += it },
            )
        }
        composeRule.onNodeWithText("See docs now").performFirstLinkClick()
        composeRule.runOnIdle {
            assertEquals(listOf("https://example.com/docs"), tapped)
            assertTrue(copied.isEmpty())
        }
    }

    @Test
    fun aLinkInAListGivesItsUrl() {
        val tapped = mutableListOf<String>()
        show {
            UiseMarkdownText("# Title\n- one https://example.org", onLinkClick = { tapped += it })
        }
        composeRule.onNodeWithText("one https://example.org").performFirstLinkClick()
        composeRule.runOnIdle { assertEquals(listOf("https://example.org"), tapped) }
    }

    /** Holds a finger on the middle of [shownText], drawn from [markdown]; says what each callback got. */
    @OptIn(ExperimentalFoundationApi::class)
    private fun longPressOnLink(markdown: String, shownText: String, x: Float = 0.5f, y: Float = 0.5f): List<String> {
        val calls = mutableListOf<String>()
        show {
            Box(Modifier.combinedClickable(onClick = { calls += "parent click" }, onLongClick = { calls += "parent" })) {
                UiseMarkdownText(
                    markdown,
                    onLinkClick = { calls += "open $it" },
                    onLinkLongClick = { calls += "long $it" },
                )
            }
        }
        composeRule.onNodeWithText(shownText, useUnmergedTree = true).performTouchInput { longClick(percentOffset(x, y)) }
        composeRule.waitForIdle()
        return calls
    }

    @Test
    fun aLongPressOnALinkGivesItsUrlAndDoesNotOpenIt() {
        val calls = longPressOnLink("see https://example.org/paragraph", "see https://example.org/paragraph")
        assertEquals(listOf("long https://example.org/paragraph"), calls)
    }

    @Test
    fun aLongPressOnALinkInAListGivesItsUrl() {
        val calls = longPressOnLink("# Title\n- one https://example.org/list", "one https://example.org/list")
        assertEquals(listOf("long https://example.org/list"), calls)
    }

    @Test
    fun aLongPressOnALinkInATableGivesItsUrl() {
        val table = "| Name | Link |\n|---|---|\n| x | https://example.net/cell |"
        assertEquals(listOf("long https://example.net/cell"), longPressOnLink(table, "https://example.net/cell"))
    }

    @Test
    fun aFingerJustAboveALinkHoldsTheLink() {
        val text = "see https://example.org/paragraph"
        assertEquals(listOf("long https://example.org/paragraph"), longPressOnLink(text, text, x = 0.7f, y = -0.2f))
    }

    @Test
    fun aLongPressBesideALinkReachesTheParent() {
        val text = "Some longer words first, then https://example.org"
        val calls = longPressOnLink(text, text, x = 0.05f, y = 0.2f)
        assertEquals(listOf("parent"), calls)
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Test
    fun tapsAndLongPressesOutsideLinksReachTheParent() {
        var clicks = 0
        var longClicks = 0
        val tapped = mutableListOf<String>()
        show {
            Box(Modifier.combinedClickable(onClick = { clicks++ }, onLongClick = { longClicks++ })) {
                UiseMarkdownText(
                    "Some words [link](https://example.com)",
                    onLinkClick = { tapped += it },
                    modifier = Modifier.testTag(TAG),
                )
            }
        }
        val node = composeRule.onNodeWithTag(TAG, useUnmergedTree = true)
        node.performTouchInput { longClick(centerLeft.copy(x = centerLeft.x + 4f)) }
        node.performTouchInput { click(centerLeft.copy(x = centerLeft.x + 4f)) }
        composeRule.runOnIdle {
            assertEquals(1, longClicks)
            assertEquals(1, clicks)
            assertEquals(emptyList<String>(), tapped)
        }
    }

    @Test
    fun theCopyButtonGivesTheCode() {
        val copied = mutableListOf<String>()
        show { UiseMarkdownText("```\nval a = 1\n  b()\n```", onLinkClick = {}, onCopyCode = { copied += it }) }
        composeRule.onNodeWithContentDescription("Copy code").performClick()
        composeRule.runOnIdle { assertEquals(listOf("val a = 1\n  b()"), copied) }
    }

    @Test
    fun theCopyButtonUsesTheClipboardByDefault() {
        show { UiseMarkdownText("```\nprint(1)\n```", onLinkClick = {}) }
        composeRule.onNodeWithContentDescription("Copy code").performClick()
        composeRule.waitForIdle()
        val clipboard =
            ApplicationProvider.getApplicationContext<Context>().getSystemService(ClipboardManager::class.java)
        assertEquals("print(1)", clipboard.primaryClip?.getItemAt(0)?.text?.toString())
    }

    private val table = "| a | b |\n|---|---|\n| 1 | **2** |"

    @Test
    fun theExpandButtonsGiveTheirBlock() {
        val opened = mutableListOf<UiseMarkdownBlock>()
        show { UiseMarkdownText("$table\n\n```kotlin\nx()\n```", onLinkClick = {}, onExpand = { opened += it }) }
        composeRule.onNodeWithContentDescription("Open table full screen").performClick()
        composeRule.onNodeWithContentDescription("Open code full screen").performClick()
        composeRule.runOnIdle {
            assertEquals(listOf("a", "b"), (opened[0] as UiseMarkdownBlock.Table).header.map { it.text })
            assertEquals(UiseMarkdownBlock.Code("x()", "kotlin"), opened[1])
        }
    }

    @Test
    fun withoutACallbackThereIsNoExpandButton() {
        show { UiseMarkdownText(table, onLinkClick = {}) }
        composeRule.onNodeWithContentDescription("Open table full screen").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Copy table").assertExists()
    }

    @Test
    fun aTableIsCopiedAsTextAndAsHtml() {
        show { UiseMarkdownText(table, onLinkClick = {}) }
        composeRule.onNodeWithContentDescription("Copy table").performClick()
        composeRule.waitForIdle()
        val clipboard =
            ApplicationProvider.getApplicationContext<Context>().getSystemService(ClipboardManager::class.java)
        val item = clipboard.primaryClip?.getItemAt(0)
        assertEquals("a\tb\n1\t2", item?.text?.toString())
        assertTrue(item?.htmlText.orEmpty().contains("<td><b>2</b></td>"))
    }

    @Test
    fun aLongPressOnAButtonDoesNotPressIt() {
        val calls = mutableListOf<String>()
        show {
            UiseMarkdownText(
                table,
                onLinkClick = {},
                onCopyTable = { calls += "copy" },
                onExpand = { calls += "expand" },
                onButtonLongClick = { calls += "long" },
            )
        }
        composeRule.onNodeWithContentDescription("Open table full screen").performTouchInput { longClick() }
        composeRule.onNodeWithContentDescription("Copy table").performTouchInput { longClick() }
        composeRule.runOnIdle { assertEquals(listOf("long", "long"), calls) }
    }

    @Test
    fun aShortTextIsNarrow() {
        for (text in listOf("Ok", "# Hi\nyou", "- a\n- b", "|a|b|\n|-|-|\n|1|2|", "> q", "```\nx\n```")) {
            show {
                Box(Modifier.fillMaxWidth()) { UiseMarkdownText(text, onLinkClick = {}, modifier = Modifier.testTag(TAG)) }
            }
            val width = composeRule.onNodeWithTag(TAG, useUnmergedTree = true).getBoundsInRoot().width
            assertTrue("$text: $width", width < 150.dp)
        }
    }

    @Test
    fun aLongTextTakesTheWidthItIsGiven() {
        show {
            Box(Modifier.width(300.dp)) {
                UiseMarkdownText("word ".repeat(100) + "\n\n---", onLinkClick = {}, modifier = Modifier.testTag(TAG))
            }
        }
        assertEquals(300.dp, composeRule.onNodeWithTag(TAG, useUnmergedTree = true).getBoundsInRoot().width)
    }

    @Test
    fun largeEmojiDoNotFollowTheFontScale() {
        val heights =
            listOf(1f, 2f).map { scale ->
                show(scale) { UiseMarkdownText("\uD83D\uDC4D", onLinkClick = {}, modifier = Modifier.testTag(TAG)) }
                composeRule.onNodeWithTag(TAG, useUnmergedTree = true).getBoundsInRoot().height
            }
        assertEquals(heights[0], heights[1])
        assertTrue("${heights[0]}", heights[0] >= UiseMarkdownDefaults.LargeEmojiSize)
        assertTrue("${heights[0]}", heights[0] < UiseMarkdownDefaults.LargeEmojiSize * 1.5f)
    }

    @Test
    fun emojiCanStaySmall() {
        show { UiseMarkdownText("\uD83D\uDC4D", onLinkClick = {}, largeEmoji = false, modifier = Modifier.testTag(TAG)) }
        assertTrue(composeRule.onNodeWithTag(TAG, useUnmergedTree = true).getBoundsInRoot().height < 40.dp)
    }

    @Test
    fun hostileLayoutsAreShown() {
        val texts =
            listOf(
                "> ".repeat(40) + "deep",
                (0 until 40).joinToString("\n") { "  ".repeat(it) + "- item" },
                "|" + (0 until 60).joinToString("|") { "c$it" } + "|\n|" + "-|".repeat(60) + "\n" +
                    ("|" + "x|".repeat(60) + "\n").repeat(15),
                "|a|b|\n|-|-|\n" + "|1|2|\n".repeat(400),
                "```\n" + "x".repeat(20_000) + "\n```",
                "a".repeat(20_000),
                "- x\n".repeat(600),
            )
        for (text in texts) {
            show { UiseMarkdownText(text, onLinkClick = {}, modifier = Modifier.testTag(TAG)) }
            composeRule.onNodeWithTag(TAG, useUnmergedTree = true).getBoundsInRoot()
        }
    }

    @Test
    fun directionComesFromTheFirstLetter() {
        assertEquals(LayoutDirection.Ltr, firstStrongDirection("12. Hello \u05e9"))
        assertEquals(LayoutDirection.Rtl, firstStrongDirection("- \u05e9\u05dc\u05d5\u05dd hello"))
        assertEquals(LayoutDirection.Rtl, firstStrongDirection("\u0645\u0631\u062d\u0628\u0627"))
        assertNull(firstStrongDirection("123 \uD83D\uDC4D !"))
    }
}
