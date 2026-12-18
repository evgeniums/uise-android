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
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextRange
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
class UiseRichClipboardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private val field get() = composeRule.onNodeWithTag(FIELD)

    private fun show(state: UiseRichTextEditorState) {
        composeRule.setContent { UiseTheme { UiseRichTextField(state, Modifier.fillMaxWidth().testTag(FIELD)) } }
        field.requestFocus()
    }

    /** Selects [range] of the text, and lets the field see the selection, as it does before a person taps Copy. */
    private fun select(
        state: UiseRichTextEditorState,
        range: TextRange,
    ) {
        composeRule.runOnIdle { state.textFieldState.edit { selection = range } }
        composeRule.waitForIdle()
    }

    private fun clip(): ClipData = context.getSystemService(ClipboardManager::class.java).primaryClip!!

    private fun rich(markdown: String) = uiseRichTextFromMarkdown(markdown, SCHEME)

    // --- The part of the text that is copied ---

    @Test
    fun `a slice keeps the styles of its part, clipped`() {
        val whole = rich("**bold** and *it* here")
        val slice = sliceRich(whole, 2, 11)
        assertEquals("ld and it", slice.text)
        assertEquals("**ld** and *it*", uiseWriteMarkdown(slice))
    }

    @Test
    fun `a slice of several lines keeps their formats`() {
        val whole = rich("# Head\n\n- one\n- two\n\nafter")
        val slice = sliceRich(whole, whole.text.indexOf("one"), whole.text.indexOf("after"))
        assertEquals("one\ntwo\n", slice.text)
        assertEquals(listOf(UiseLineKind.Bullet(), UiseLineKind.Bullet(), UiseLineKind.Paragraph), slice.lines.map { it.kind })
    }

    @Test
    fun `a slice that cuts a mention keeps its text and drops the mention`() {
        val whole = rich("hi [Ann](app-mention:u1) and [Bob](app-mention:u2)")
        val cut = sliceRich(whole, 0, whole.text.indexOf("Ann") + 1)
        assertEquals("hi A", cut.text)
        assertTrue(cut.spans.none { it.style is UiseRichStyle.Mention })
        val whole2 = sliceRich(whole, 0, whole.text.indexOf("Ann") + 3)
        assertEquals(listOf<UiseRichStyle>(UiseRichStyle.Mention("u1")), whole2.spans.map { it.style })
    }

    @Test
    fun `the plain text has the markers of the lines it starts at, with plain spaces`() {
        val whole = rich("- one\n- two\n\n1. first\n2. second")
        assertEquals("one\ntwo\nfirst\nsecond", whole.text)
        assertEquals("• one\n• two\n1. first\n2. second", plainSelection(whole, 0, whole.text.length))
        // From the middle of a line: no marker for that line.
        assertEquals("ne\n• two", plainSelection(whole, 1, whole.text.indexOf("two") + 3))
        assertEquals("rst", plainSelection(whole, whole.text.indexOf("first") + 2, whole.text.indexOf("first") + 5))
        // From the start of a line the marker is part of the selection.
        assertEquals("1. fi", plainSelection(whole, whole.text.indexOf("first"), whole.text.indexOf("first") + 2))
    }

    @Test
    fun `a copy is of the selection when its text is in the shown text, in order`() {
        val selected = UiseSelectedRich(rich("one\ntwo"), "")
        assertTrue(isSelectionOf(selected, "one\ntwo"))
        // The shown text has the list markers, and a zero-width space for a new line at the edge of a list.
        assertTrue(isSelectionOf(selected, "• one​• two"))
        assertFalse(isSelectionOf(selected, "other text"))
        assertFalse(isSelectionOf(selected, "one"))
    }

    // --- The HTML ---

    @Test
    fun `the html has the styles, links and mentions`() {
        val html = uiseWriteHtml(rich("**b** *i* ~~s~~ `c` [l](https://a.example/?x=1&y=2) [Ann](app-mention:u1) a < b"), SCHEME)
        assertTrue(html, html.contains("<b>b</b>"))
        assertTrue(html, html.contains("<i>i</i>"))
        assertTrue(html, html.contains("<s>s</s>"))
        assertTrue(html, html.contains("<code>c</code>"))
        assertTrue(html, html.contains("<a href=\"https://a.example/?x=1&amp;y=2\">l</a>"))
        assertTrue(html, html.contains("<a href=\"app-mention:u1\">Ann</a>"))
        assertTrue(html, html.contains("a &lt; b"))
        // Without a mention scheme a mention is its text.
        assertFalse(uiseWriteHtml(rich("[Ann](app-mention:u1)")).contains("<a "))
    }

    @Test
    fun `the html has lists that nest, numbers that start where they did, quotes, code and rules`() {
        val html = uiseWriteHtml(rich("- one\n  - nested\n- two\n\n3. third\n4. fourth\n\n> quoted\n\n```\ncode <b>\n```\n\n---"))
        assertTrue(html, html.contains("<ul><li>one<ul><li>nested</li></ul></li><li>two</li></ul>"))
        assertTrue(html, html.contains("<ol start=\"3\"><li>third</li><li>fourth</li></ol>"))
        assertTrue(html, html.contains("<blockquote><div>quoted</div></blockquote>"))
        assertTrue(html, html.contains("<pre><code>code &lt;b&gt;</code></pre>"))
        assertTrue(html, html.contains("<hr>"))
    }

    @Test
    fun `what the html writer writes the html reader reads back`() {
        val markdown =
            "# Title\n\n**bold** *it* ~~gone~~ `code` [link](https://example.com/a)\n\n" +
                "- one\n  - nested\n- two\n\n3. third\n4. fourth\n\n> quoted\n\nplain  text\n\n```\nline 1\nline 2\n```\n\n---\n\nend"
        val original = rich(markdown)
        val back = uiseRichTextFromHtml(uiseWriteHtml(original, SCHEME), SCHEME)
        // Runs of spaces come back as no-break spaces, and an ordered list's start is not read.
        val expected = uiseWriteMarkdown(original).replace("plain  text", "plain  text").replace("3. third\n4. fourth", "1. third\n2. fourth")
        assertEquals(expected.replace(' ', ' '), uiseWriteMarkdown(back).replace(' ', ' ').replace("plain  text", "plain  text"))
    }

    // --- The field's copy, cut and paste ---

    @Test
    fun `a copy of formatted text puts html, markdown and text on the clipboard, and a paste takes them back`() {
        val state = UiseRichTextEditorState("**bold** and *it* here", options = UiseRichTextEditorOptions(SCHEME))
        show(state)
        select(state, TextRange(0, 8))
        field.performSemanticsAction(SemanticsActions.CopyText)
        composeRule.waitForIdle()
        val clip = clip()
        assertEquals("bold and", clip.getItemAt(0).text.toString())
        assertTrue(clip.getItemAt(0).htmlText, clip.getItemAt(0).htmlText.contains("<b>bold</b> and"))
        assertEquals("**bold** and", clip.description.extras?.getString(UISE_MARKDOWN_EXTRA))

        val end = state.textFieldState.text.length
        select(state, TextRange(end))
        field.performSemanticsAction(SemanticsActions.PasteText)
        composeRule.runOnIdle {
            val rich = state.richText
            assertEquals("bold and it herebold and", rich.text)
            assertTrue(rich.spans.contains(UiseRichSpan(UiseRichStyle.Bold, end, end + 4)))
        }
    }

    @Test
    fun `a cut takes the formatting of the text it deleted`() {
        val state = UiseRichTextEditorState("**bold** and *it* here", options = UiseRichTextEditorOptions(SCHEME))
        show(state)
        select(state, TextRange(0, 4))
        field.performSemanticsAction(SemanticsActions.CutText)
        composeRule.waitForIdle()
        composeRule.runOnIdle { assertEquals(" and it here", state.plainText()) }
        val clip = clip()
        assertTrue(clip.getItemAt(0).htmlText, clip.getItemAt(0).htmlText.contains("<b>bold</b>"))
        assertEquals("**bold**", clip.description.extras?.getString(UISE_MARKDOWN_EXTRA))
        // Pasted back at the start, it is bold again.
        select(state, TextRange(0))
        field.performSemanticsAction(SemanticsActions.PasteText)
        composeRule.runOnIdle { assertEquals("**bold** and *it* here", state.markdown()) }
    }

    @Test
    fun `a copy of a list keeps the list and has no shown-text debris in its plain text`() {
        val state = UiseRichTextEditorState("- one\n- two\n\nafter", options = UiseRichTextEditorOptions(SCHEME))
        show(state)
        select(state, TextRange(0, "one\ntwo".length))
        field.performSemanticsAction(SemanticsActions.CopyText)
        composeRule.waitForIdle()
        val clip = clip()
        assertEquals("• one\n• two", clip.getItemAt(0).text.toString())
        assertTrue(clip.getItemAt(0).htmlText, clip.getItemAt(0).htmlText.contains("<ul><li>one</li><li>two</li></ul>"))
        assertEquals("- one\n- two", clip.description.extras?.getString(UISE_MARKDOWN_EXTRA))
        // At the end of a line the first pasted line joins it, and the second one is a list item again.
        select(state, TextRange(state.textFieldState.text.length))
        field.performSemanticsAction(SemanticsActions.PasteText)
        composeRule.runOnIdle {
            val rich = state.richText
            assertEquals("one\ntwo\nafterone\ntwo", rich.text)
            assertEquals(listOf(UiseLineKind.Bullet(), UiseLineKind.Bullet(), UiseLineKind.Paragraph, UiseLineKind.Bullet()), rich.lines.map { it.kind })
        }
    }

    @Test
    fun `a copy in the markdown mode is left as the field makes it`() {
        val state = UiseRichTextEditorState("**bold** and", mode = UiseEditingMode.Markdown)
        show(state)
        select(state, TextRange(0, 8))
        field.performSemanticsAction(SemanticsActions.CopyText)
        composeRule.waitForIdle()
        val clip = clip()
        assertEquals("**bold**", clip.getItemAt(0).text.toString())
        assertNull(clip.getItemAt(0).htmlText)
        assertNull(clip.description.extras?.getString(UISE_MARKDOWN_EXTRA))
    }

    @Test
    fun `a paste of the markdown of a clip takes the markdown, not the html or the text`() {
        val state = UiseRichTextEditorState(options = UiseRichTextEditorOptions(SCHEME))
        val clip = ClipData.newHtmlText("x", "shown", "<i>shown</i>")
        clip.description.extras = android.os.PersistableBundle().apply { putString(UISE_MARKDOWN_EXTRA, "- [x] done\n- [ ] todo") }
        assertTrue(pasteInto(state, clip, context) {})
        assertEquals("- [x] done\n- [ ] todo", state.markdown())
        assertNotNull(state.richText.lines.first().kind as? UiseLineKind.Bullet)
        // The Markdown mode takes the source as it is, the Plain mode the text.
        state.switchMode(UiseEditingMode.Markdown)
        state.clear()
        assertTrue(pasteInto(state, clip, context) {})
        assertEquals("- [x] done\n- [ ] todo", state.plainText())
        state.switchMode(UiseEditingMode.Plain)
        state.clear()
        assertTrue(pasteInto(state, clip, context) {})
        assertEquals("shown", state.plainText())
    }

    @Test
    fun `a formatted clip pastes as a link and is its title as plain text`() {
        val clip = uiseFormattedClip("Trail club ", "[Trail club](app-mention:chat:42) ", "Trail club")
        assertEquals("Trail club ", clip.getItemAt(0).text.toString())
        val state = UiseRichTextEditorState(options = UiseRichTextEditorOptions(SCHEME))
        assertTrue(pasteInto(state, clip, context) {})
        assertEquals("Trail club ", state.richText.text)
        assertEquals(listOf<UiseRichStyle>(UiseRichStyle.Mention("chat:42")), state.richText.spans.map { it.style })
        // The space that goes on after the link is not part of it.
        assertEquals("Trail club".length, state.richText.spans.single().end)
        // A plain-text field gets the title.
        state.switchMode(UiseEditingMode.Plain)
        state.clear()
        assertTrue(pasteInto(state, clip, context) {})
        assertEquals("Trail club ", state.plainText())
    }

    @Test
    fun `an anchor that came as plain text pastes as a link in the formatted mode`() {
        val state = UiseRichTextEditorState(options = UiseRichTextEditorOptions(SCHEME))
        val clip = ClipData.newPlainText("x", "[Trail club](app-mention:chat:42) [Maps](app-mention:chat:7)")
        assertTrue(pasteInto(state, clip, context) {})
        assertEquals(listOf<UiseRichStyle>(UiseRichStyle.Mention("chat:42"), UiseRichStyle.Mention("chat:7")), state.richText.spans.map { it.style })
        // The Markdown mode keeps the source.
        state.switchMode(UiseEditingMode.Markdown)
        state.clear()
        assertTrue(pasteInto(state, clip, context) {})
        assertEquals("[Trail club](app-mention:chat:42) [Maps](app-mention:chat:7)", state.plainText())
        // The Plain mode keeps it as text, too.
        state.switchMode(UiseEditingMode.Plain)
        state.clear()
        assertTrue(pasteInto(state, clip, context) {})
        assertEquals("[Trail club](app-mention:chat:42) [Maps](app-mention:chat:7)", state.plainText())
    }

    @Test
    fun `text that only looks like a link stays plain`() {
        val state = UiseRichTextEditorState(options = UiseRichTextEditorOptions(SCHEME))
        for (text in listOf("[Site](https://example.com)", "see [Trail](app-mention:chat:42) here", "[Trail](other-mention:chat:42)", "[Trail](app-mention:chat:42) and more")) {
            state.clear()
            assertTrue(pasteInto(state, ClipData.newPlainText("x", text), context) {})
            assertTrue("$text: no mention", state.richText.spans.none { it.style is UiseRichStyle.Mention })
            assertEquals(text, state.richText.text)
        }
    }
}
