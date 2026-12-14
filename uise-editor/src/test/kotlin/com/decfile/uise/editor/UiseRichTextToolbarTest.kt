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

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.editor.UiseRichTextToolbarButton.Blockquote
import com.decfile.uise.editor.UiseRichTextToolbarButton.Bold
import com.decfile.uise.editor.UiseRichTextToolbarButton.BulletList
import com.decfile.uise.editor.UiseRichTextToolbarButton.ClearFormatting
import com.decfile.uise.editor.UiseRichTextToolbarButton.CodeBlock
import com.decfile.uise.editor.UiseRichTextToolbarButton.Heading
import com.decfile.uise.editor.UiseRichTextToolbarButton.HorizontalRule
import com.decfile.uise.editor.UiseRichTextToolbarButton.IndentDecrease
import com.decfile.uise.editor.UiseRichTextToolbarButton.IndentIncrease
import com.decfile.uise.editor.UiseRichTextToolbarButton.InlineCode
import com.decfile.uise.editor.UiseRichTextToolbarButton.Italic
import com.decfile.uise.editor.UiseRichTextToolbarButton.Link
import com.decfile.uise.editor.UiseRichTextToolbarButton.NumberedList
import com.decfile.uise.editor.UiseRichTextToolbarButton.Redo
import com.decfile.uise.editor.UiseRichTextToolbarButton.RemoveLink
import com.decfile.uise.editor.UiseRichTextToolbarButton.Strikethrough
import com.decfile.uise.editor.UiseRichTextToolbarButton.Underline
import com.decfile.uise.editor.UiseRichTextToolbarButton.Undo
import com.decfile.uise.theme.UiseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The buttons of a toolbar without Remove link and Mention: the caret is outside a link and no host lists people. */
private val Usual = UiseRichTextToolbarButton.entries - RemoveLink - UiseRichTextToolbarButton.Mention

@RunWith(AndroidJUnit4::class)
// Wide enough for every button; the narrow cases set their own width.
@Config(sdk = [34], qualifiers = "w1280dp-h800dp-mdpi")
class UiseRichTextToolbarTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show(
        state: UiseRichTextEditorState,
        width: Dp = 1000.dp,
        onLink: (UiseLinkRequest) -> Unit = {},
        onMention: (() -> Unit)? = null,
    ) {
        composeRule.setContent {
            UiseTheme {
                UiseRichTextToolbar(
                    state,
                    onLinkRequest = onLink,
                    modifier = Modifier.width(width),
                    onClose = {},
                    onMentionRequest = onMention,
                )
            }
        }
    }

    private fun button(label: String) = composeRule.onNodeWithContentDescription(label)

    @Test
    fun `buttons leave the bar in the desktop's order`() {
        // Close and the mode never leave; the more button takes a place as soon as one button has left.
        assertEquals(listOf(Undo, Redo, Bold, Italic), uiseToolbarLayout(360.dp, Usual, fixed = 2).bar)
        assertEquals(listOf(Undo, Redo, Bold, Italic, Underline), uiseToolbarLayout(420.dp, Usual, fixed = 2).bar)
        val wide = uiseToolbarLayout(600.dp, Usual, fixed = 2)
        assertEquals(listOf(Undo, Redo, Bold, Italic, Underline, Strikethrough, InlineCode, Heading), wide.bar)
        assertEquals(
            listOf(BulletList, NumberedList, IndentIncrease, IndentDecrease, Blockquote, CodeBlock, HorizontalRule, Link, ClearFormatting),
            wide.overflow,
        )
        assertEquals(UiseToolbarLayout(Usual, emptyList()), uiseToolbarLayout(1000.dp, Usual, fixed = 2))
        // Without Close there is room for one more.
        assertEquals(listOf(Undo, Redo, Bold, Italic, Underline), uiseToolbarLayout(360.dp, Usual, fixed = 1).bar)
    }

    @Test
    fun `a narrow bar keeps the most used buttons and the rest are in the more menu`() {
        val state = UiseRichTextEditorState("text")
        show(state, width = 360.dp)
        button("Bold").assertExists()
        button("Italic").assertExists()
        button("Underline").assertDoesNotExist()
        button("More formatting options").performClick()
        button("Underline").assertExists()
        button("Clear formatting").assertExists()
        composeRule.runOnIdle { state.textFieldState.edit { selection = TextRange(0, 4) } }
        button("Underline").performClick()
        composeRule.runOnIdle { assertEquals("_text_", state.markdown()) }
        // The grid closes after an action.
        button("Clear formatting").assertDoesNotExist()
    }

    @Test
    fun `toggles show the formatting at the caret`() {
        val state = UiseRichTextEditorState("**bold** - [link](https://x.y)\n- item")
        show(state)
        composeRule.runOnIdle { state.textFieldState.edit { selection = TextRange(2) } }
        button("Bold").assertIsOn()
        button("Bulleted list").assertIsOff()
        button("Remove link").assertDoesNotExist()
        composeRule.runOnIdle { state.textFieldState.edit { selection = TextRange(9) } }
        button("Bold").assertIsOff()
        button("Remove link").assertExists()
        composeRule.runOnIdle { state.textFieldState.edit { selection = TextRange(state.plainText().length) } }
        button("Bulleted list").assertIsOn()
        button("Increase indent").assertIsNotEnabled()
        button("Decrease indent").assertIsEnabled()
        button("Bold").performClick()
        composeRule.runOnIdle { assertEquals(true, state.formatState.bold) }
        button("Bold").assertIsOn()
    }

    @Test
    fun `undo and redo are enabled when there is something to take back`() {
        val state = UiseRichTextEditorState("text")
        show(state)
        button("Undo").assertIsNotEnabled()
        button("Redo").assertIsNotEnabled()
        composeRule.runOnIdle {
            state.textFieldState.edit { selection = TextRange(0, 4) }
            state.toggle(UiseRichStyle.Italic)
        }
        button("Undo").assertIsEnabled().performClick()
        button("Redo").assertIsEnabled()
        composeRule.runOnIdle { assertEquals("text", state.markdown()) }
    }

    @Test
    fun `outside the Formatted mode the formatting is greyed and Link stays in the Markdown mode`() {
        val state = UiseRichTextEditorState("text")
        show(state)
        button("Editing mode").performClick()
        composeRule.onNodeWithText("Markdown source").performClick()
        composeRule.runOnIdle { assertEquals(UiseEditingMode.Markdown, state.mode) }
        button("Bold").assertIsNotEnabled()
        button("Heading").assertIsNotEnabled()
        button("Clear formatting").assertIsNotEnabled()
        button("Insert link").assertIsEnabled()
        button("Editing mode").performClick()
        composeRule.onNodeWithText("Plain text").performClick()
        button("Insert link").assertIsNotEnabled()
        button("Undo").assertIsNotEnabled()
    }

    @Test
    fun `a second tap on the mode button closes its menu`() {
        show(UiseRichTextEditorState("text"))
        button("Editing mode").performClick()
        composeRule.onNodeWithText("Markdown source").assertExists()
        button("Editing mode").performClick()
        composeRule.onNodeWithText("Markdown source").assertDoesNotExist()
        button("Editing mode").performClick()
        composeRule.onNodeWithText("Markdown source").assertExists()
    }

    @Test
    fun `a tap on the button of an open menu closes it, though the popup is dismissed first`() {
        // On a device the touch goes down outside the popup, which dismisses it, and then clicks the button.
        val menu = ToolbarMenuState()
        menu.onButtonDown(100)
        menu.onButtonClick()
        assertEquals(true, menu.open)
        menu.onButtonDown(500)
        menu.onDismissRequest(501)
        menu.onButtonClick()
        assertEquals(false, menu.open)
        // A tap elsewhere closed it before: the next tap on the button opens it.
        menu.onButtonDown(900)
        menu.onButtonClick()
        assertEquals(true, menu.open)
        menu.onDismissRequest(1000)
        menu.onButtonDown(1200)
        menu.onButtonClick()
        assertEquals(true, menu.open)
    }

    @Test
    fun `heading opens its levels`() {
        val state = UiseRichTextEditorState("Title")
        show(state)
        button("Heading").performClick()
        composeRule.onNodeWithText("Heading 2").performClick()
        composeRule.runOnIdle { assertEquals("## Title", state.markdown()) }
        button("Heading").performClick()
        composeRule.onNodeWithText("Normal text").performClick()
        composeRule.runOnIdle { assertEquals("Title", state.markdown()) }
    }

    @Test
    fun `heading in the more menu opens its levels too`() {
        val state = UiseRichTextEditorState("Title")
        show(state, width = 360.dp)
        button("More formatting options").performClick()
        button("Heading").performClick()
        composeRule.onNodeWithText("Heading 1").performClick()
        composeRule.runOnIdle { assertEquals("# Title", state.markdown()) }
    }

    @Test
    fun `every button has a spoken name, and Link and Mention call the host`() {
        val state = UiseRichTextEditorState("[a](https://x.y)")
        var link: UiseLinkRequest? = null
        var mentions = 0
        show(state, width = 1200.dp, onLink = { link = it }, onMention = { mentions++ })
        composeRule.runOnIdle { state.textFieldState.edit { selection = TextRange(1) } }
        val labels =
            listOf(
                "Close", "Editing mode", "Undo", "Redo", "Bold", "Italic", "Underline", "Strikethrough", "Inline code", "Heading",
                "Bulleted list", "Numbered list", "Increase indent", "Decrease indent", "Quote", "Code block",
                "Horizontal rule", "Insert link", "Remove link", "Mention someone", "Clear formatting",
            )
        for (label in labels) button(label).assertExists()
        button("More formatting options").assertDoesNotExist()
        button("Insert link").performClick()
        button("Mention someone").performClick()
        composeRule.runOnIdle {
            assertEquals(UiseLinkRequest("a", "https://x.y", 0, 1), link)
            assertEquals(1, mentions)
        }
    }
}
