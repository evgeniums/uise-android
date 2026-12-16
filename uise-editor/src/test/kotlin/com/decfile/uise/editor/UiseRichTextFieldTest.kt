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

import android.content.ClipData
import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import kotlinx.coroutines.runBlocking
import androidx.compose.ui.text.TextRange
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

private const val FIELD = "editor"
private const val SCHEME = "app-mention"

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w1280dp-h800dp-mdpi")
class UiseRichTextFieldTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    /** The toolbar, the field and the link dialog, as a composer holds them. */
    private fun show(
        state: UiseRichTextEditorState,
        placeholder: String? = null,
    ) {
        composeRule.setContent {
            UiseTheme {
                var link by remember { mutableStateOf<UiseLinkRequest?>(null) }
                Column {
                    UiseRichTextToolbar(state, onLinkRequest = { link = it })
                    UiseRichTextField(state, Modifier.fillMaxWidth().testTag(FIELD), placeholder = placeholder, onLinkRequest = { link = it })
                }
                link?.let { request ->
                    UiseLinkDialog(
                        request,
                        onConfirm = { url, title ->
                            state.insertLink(request, url, title)
                            link = null
                        },
                        onDismiss = { link = null },
                    )
                }
            }
        }
    }

    private val field get() = composeRule.onNodeWithTag(FIELD)

    @Test
    fun `typing with the toolbar writes markdown`() {
        val state = UiseRichTextEditorState()
        show(state)
        field.performTextInput("Say ")
        composeRule.onNodeWithContentDescription("Bold").performClick()
        field.performTextInput("hello")
        composeRule.onNodeWithContentDescription("Bold").performClick()
        field.performTextInput(" now\n")
        composeRule.onNodeWithContentDescription("Bulleted list").performClick()
        field.performTextInput("item")
        composeRule.runOnIdle { assertEquals("Say **hello** now\n\n- item", state.markdown()) }
    }

    @Test
    fun `an edit of the keyboard that leaves the text as it was is no undo step`() {
        // A keyboard that takes the focus may write the word at the caret again, as the same word.
        val markdown = "**Bold** and *more*\n\n- one\n- two"
        val state = UiseRichTextEditorState(markdown)
        show(state)
        field.requestFocus()
        val text = composeRule.runOnIdle { state.textFieldState.text.toString() }
        field.performTextReplacement(text)
        composeRule.runOnIdle {
            assertFalse(state.canUndo)
            assertEquals(markdown, state.markdown())
        }
    }

    @Test
    fun `ctrl z and ctrl shift z of a hardware keyboard undo and redo`() {
        val state = UiseRichTextEditorState("start")
        show(state)
        field.requestFocus()
        composeRule.runOnIdle {
            state.textFieldState.edit { selection = TextRange(0, 5) }
            state.toggle(UiseRichStyle.Italic)
        }
        field.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Z) } }
        composeRule.runOnIdle { assertEquals("start", state.markdown()) }
        field.performKeyInput { withKeyDown(Key.CtrlLeft) { withKeyDown(Key.ShiftLeft) { pressKey(Key.Z) } } }
        composeRule.runOnIdle { assertEquals("*start*", state.markdown()) }
        field.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Z) } }
        field.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Y) } }
        composeRule.runOnIdle { assertEquals("*start*", state.markdown()) }
    }

    @Test
    fun `backspace removes a mention whole`() {
        val state = UiseRichTextEditorState("hi [Ann](app-mention:u1)", options = UiseRichTextEditorOptions(SCHEME))
        show(state)
        field.requestFocus()
        field.performKeyInput { pressKey(Key.Backspace) }
        composeRule.runOnIdle { assertEquals("hi ", state.plainText()) }
    }

    @Test
    fun `the link dialog puts a link on the selection`() {
        val state = UiseRichTextEditorState("see the notes")
        show(state)
        composeRule.runOnIdle { state.textFieldState.edit { selection = TextRange(4, 13) } }
        composeRule.onNodeWithContentDescription("Insert link").performClick()
        composeRule.onNodeWithTag(UiseLinkDialogTags.ADDRESS).performTextInput("example.com/notes")
        composeRule.onNodeWithText("Apply").performClick()
        composeRule.runOnIdle { assertEquals("see [the notes](https://example.com/notes)", state.markdown()) }
        composeRule.onNodeWithText("Apply").assertDoesNotExist()
    }

    @Test
    fun `the link dialog edits the link at the caret, the whole of it`() {
        val state = UiseRichTextEditorState("a [link](https://old.example) b")
        show(state)
        composeRule.runOnIdle { state.textFieldState.edit { selection = TextRange(4) } }
        composeRule.onNodeWithContentDescription("Insert link").performClick()
        composeRule.onNodeWithText("Edit link").assertExists()
        composeRule.onNodeWithText("https://old.example").assertExists()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.runOnIdle { assertEquals("a [link](https://old.example) b", state.markdown()) }
    }

    @Test
    fun `the placeholder shows while the text is empty`() {
        val state = UiseRichTextEditorState()
        show(state, placeholder = "Message")
        composeRule.onNodeWithText("Message").assertExists()
        field.performTextInput("x")
        composeRule.onNodeWithText("Message").assertDoesNotExist()
    }

    @Test
    fun `a paste keeps html formatting, takes plain text as it is and hands files over`() {
        val state = UiseRichTextEditorState(options = UiseRichTextEditorOptions(SCHEME, maxLength = 40))
        val files = ArrayList<Uri>()
        assertTrue(pasteInto(state, ClipData.newHtmlText("x", "bold and", "<p><b>bold</b> and</p>"), context) { files += it })
        assertTrue(pasteInto(state, ClipData.newPlainText("x", " *star*"), context) { files += it })
        assertEquals("**bold** and \\*star\\*", state.markdown())
        val image = Uri.parse("content://images/1")
        assertTrue(pasteInto(state, ClipData("x", arrayOf("image/png"), ClipData.Item(image)), context) { files += it })
        assertEquals(listOf(image), files)
        // Over the limit: refused whole.
        assertFalse(pasteInto(state, ClipData.newPlainText("x", "y".repeat(40)), context) { files += it })
        assertEquals("bold and *star*", state.plainText())
        // The Plain mode takes the plain text that comes with the HTML.
        state.switchMode(UiseEditingMode.Plain)
        state.clear()
        assertTrue(pasteInto(state, ClipData.newHtmlText("x", "plain", "<i>it</i>"), context) {})
        assertEquals("plain", state.plainText())
    }

    @Test
    fun `the field's paste goes through the editor`() {
        val state = UiseRichTextEditorState(options = UiseRichTextEditorOptions(SCHEME, maxLength = 10))
        var clipboard: Clipboard? = null
        var rejected = 0
        composeRule.setContent {
            clipboard = LocalClipboard.current
            UiseTheme { UiseRichTextField(state, Modifier.fillMaxWidth().testTag(FIELD), onInsertRejected = { rejected++ }) }
        }
        field.requestFocus()
        runBlocking { clipboard!!.setClipEntry(ClipEntry(ClipData.newHtmlText("x", "bold", "<b>bold</b>"))) }
        field.performSemanticsAction(SemanticsActions.PasteText)
        composeRule.runOnIdle { assertEquals("**bold**", state.markdown()) }
        runBlocking { clipboard!!.setClipEntry(ClipEntry(ClipData.newPlainText("x", "far too long"))) }
        field.performSemanticsAction(SemanticsActions.PasteText)
        composeRule.runOnIdle {
            assertEquals("bold", state.plainText())
            assertEquals(1, rejected)
        }
    }

    @Test
    fun `the selection menu has the styles, link and clear formatting`() {
        val state = UiseRichTextEditorState("one two")
        var link: UiseLinkRequest? = null
        fun items() = richTextMenuItems(state, { it.name }) { link = it }
        assertEquals(emptyList<String>(), items().map { it.label })
        state.textFieldState.edit { selection = TextRange(0, 3) }
        assertEquals(
            listOf("Bold", "Italic", "Underline", "Strikethrough", "InlineCode", "Link", "ClearFormatting"),
            items().map { it.label },
        )
        items().first { it.label == "Bold" }.action()
        assertEquals("**one** two", state.markdown())
        items().first { it.label == "Link" }.action()
        assertEquals(UiseLinkRequest("one", null, 0, 3), link)
        state.switchMode(UiseEditingMode.Markdown)
        state.textFieldState.edit { selection = TextRange(0, 3) }
        assertEquals(listOf("Link"), items().map { it.label })
        state.switchMode(UiseEditingMode.Plain)
        state.textFieldState.edit { selection = TextRange(0, 3) }
        assertEquals(emptyList<String>(), items().map { it.label })
    }

    @Test
    fun `the keyboard options reach the field, and the default asks for nothing special`() {
        val state = UiseRichTextEditorState()
        var options by mutableStateOf(KeyboardOptions.Default)
        composeRule.setContent {
            UiseTheme { UiseRichTextField(state, Modifier.fillMaxWidth().testTag(FIELD), keyboardOptions = options) }
        }
        assertEquals(ImeAction.Default, field.fetchSemanticsNode().config[SemanticsProperties.ImeAction])
        options = KeyboardOptions(imeAction = ImeAction.Send)
        composeRule.waitForIdle()
        assertEquals(ImeAction.Send, field.fetchSemanticsNode().config[SemanticsProperties.ImeAction])
    }
}
