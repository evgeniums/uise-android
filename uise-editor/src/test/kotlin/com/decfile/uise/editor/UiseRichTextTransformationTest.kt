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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

private const val TAG = "field"

private val Look =
    UiseRichTextLook(
        linkColor = Color.Blue,
        codeFontFamily = FontFamily.Monospace,
        codeBackground = Color.LightGray,
        codeBlockColor = Color.DarkGray,
        quoteColor = Color.Gray,
        markerColor = Color.Gray,
    )

/** A bare text field with the editor's transformations: the input and output, without the editor's own field. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class UiseRichTextTransformationTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var layout: TextLayoutResult? = null

    private fun show(state: UiseRichTextEditorState) {
        composeRule.setContent {
            BasicTextField(
                state.textFieldState,
                Modifier.testTag(TAG).fillMaxWidth(),
                inputTransformation = state.inputTransformation,
                outputTransformation = UiseRichTextOutput(state, Look),
                onTextLayout = { result -> layout = result() },
            )
        }
    }

    /** The shown text, with the new lines at the edges of indented lines (shown as zero-width spaces) put back. */
    private fun shown(): String {
        composeRule.waitForIdle()
        return layout!!.layoutInput.text.text.replace('\u200B', '\n')
    }

    @Test
    fun `typed text goes through the editor and takes the style chosen at the caret`() {
        val state = UiseRichTextEditorState(options = UiseRichTextEditorOptions(mentionScheme = "app-mention"))
        show(state)
        val field = composeRule.onNodeWithTag(TAG)
        field.performTextInput("Hi ")
        composeRule.runOnIdle { state.toggle(UiseRichStyle.Bold) }
        field.performTextInput("there")
        composeRule.runOnIdle { assertEquals("Hi **there**", state.markdown()) }
        val styles = layout!!.layoutInput.text.spanStyles
        assertTrue(styles.any { it.item.fontWeight == FontWeight.Bold && it.start == 3 && it.end == 8 })
    }

    @Test
    fun `a hardware backspace removes a mention whole`() {
        val state = UiseRichTextEditorState("hi [Ann](app-mention:u1)", options = UiseRichTextEditorOptions(mentionScheme = "app-mention"))
        show(state)
        val field = composeRule.onNodeWithTag(TAG)
        field.requestFocus()
        field.performKeyInput { pressKey(Key.Backspace) }
        composeRule.runOnIdle { assertEquals("hi ", state.plainText()) }
        assertEquals("hi ", shown())
    }

    @Test
    fun `enter on an empty item leaves the list`() {
        val state = UiseRichTextEditorState("- one")
        show(state)
        val field = composeRule.onNodeWithTag(TAG)
        field.performTextInput("\n")
        assertEquals("\u2022\u2002one\n\u2022\u2002", shown())
        field.performTextInput("\n")
        composeRule.runOnIdle {
            assertEquals("one\n", state.plainText())
            assertEquals(UiseLineFormat(), state.richText.lines[1])
        }
        assertEquals("\u2022\u2002one\n", shown())
    }

    @Test
    fun `the field shows markers, headings, code blocks and both lines of an underlined struck text`() {
        val state = UiseRichTextEditorState("# Title\n\n3. three\n4. four\n   - inner\n\n```\ncode\n```\n\n_~~both~~_")
        show(state)
        assertEquals("Title\n3.\u2002three\n4.\u2002four\n\u25E6\u2002inner\n```\ncode\n```\nboth", shown())
        val text = layout!!.layoutInput.text
        assertTrue(text.spanStyles.any { it.item.fontWeight == FontWeight.Bold && it.start == 0 && it.end == 5 })
        val code = text.text.indexOf("code")
        assertTrue(text.spanStyles.any { it.item.fontFamily == FontFamily.Monospace && it.start <= code && it.end >= code + 4 })
        val both = text.text.indexOf("both")
        val decoration = text.spanStyles.single { it.start == both }.item.textDecoration!!
        assertTrue(TextDecoration.Underline in decoration && TextDecoration.LineThrough in decoration)
        assertTrue(text.paragraphStyles.any { it.item.textIndent != null && it.start == text.text.indexOf("\u25E6") })
    }

    @Test
    fun `the markdown mode shows the source, with code blocks in the code font`() {
        val state = UiseRichTextEditorState("- a\n```\nx\n```", UiseEditingMode.Markdown)
        show(state)
        assertEquals("- a\n```\nx\n```", shown())
        val text = layout!!.layoutInput.text
        assertTrue(text.spanStyles.all { it.item.fontFamily == FontFamily.Monospace })
        assertTrue(text.spanStyles.any { it.start == 4 })
    }

    @Test
    fun `undo puts the text field back`() {
        val state = UiseRichTextEditorState("a")
        show(state)
        composeRule.onNodeWithTag(TAG).performTextInput("b")
        composeRule.runOnIdle { state.undo() }
        assertEquals("a", shown())
        composeRule.runOnIdle { state.redo() }
        assertEquals("ab", shown())
    }
}
