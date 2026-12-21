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

import androidx.compose.ui.text.TextRange
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.editor.UiseLineKind.Bullet
import com.decfile.uise.editor.UiseLineKind.Heading
import com.decfile.uise.editor.UiseRichStyle.Bold
import com.decfile.uise.editor.UiseRichStyle.Code
import com.decfile.uise.editor.UiseRichStyle.Italic
import com.decfile.uise.editor.UiseRichStyle.Mention
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

private const val SCHEME = "app-mention"

/** An editor whose clock the test moves. */
private class Editor(
    markdown: String = "",
    mode: UiseEditingMode = UiseEditingMode.Formatted,
    options: UiseRichTextEditorOptions = UiseRichTextEditorOptions(mentionScheme = SCHEME),
) {
    var now = 1_000L
    val state =
        UiseRichTextEditorState(
            if (mode == UiseEditingMode.Formatted) uiseRichTextFromMarkdown(markdown, SCHEME) else UiseRichText(markdown),
            mode,
            options,
            null,
        ) { now }

    val text: String get() = state.plainText()

    /** What a keyboard does: [start] to [end] becomes [replacement], then the caret is after it. */
    fun keyboard(
        start: Int,
        end: Int,
        replacement: String,
    ) {
        val before = state.textFieldState.text.toString()
        val after = before.replaceRange(start, end, replacement)
        val result =
            state.onInput(
                before,
                state.selection,
                listOf(UiseInputChange(start, end, replacement)),
                after,
                TextRange(start + replacement.length),
            )
        state.textFieldState.edit {
            replace(0, length, result.rich.text)
            selection = result.selection
        }
    }

    /** Types [text] a character at a time at the caret, [step] milliseconds apart. */
    fun type(
        text: String,
        step: Long = 100,
    ) {
        for (c in text) {
            now += step
            val caret = state.selection.start
            keyboard(caret, caret, c.toString())
        }
    }

    fun backspace() {
        now += 100
        val selection = state.selection
        if (selection.collapsed) keyboard(selection.start - 1, selection.start, "") else keyboard(selection.min, selection.max, "")
    }

    fun select(
        start: Int,
        end: Int = start,
    ) {
        state.textFieldState.edit { selection = TextRange(start, end) }
        state.onSelectionChanged()
    }
}

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class UiseRichTextEditorStateTest {
    @Test
    fun `a style chosen at the caret goes on the typed text and the formatting comes out as markdown`() {
        val editor = Editor()
        editor.type("Hi ")
        editor.state.toggle(Bold)
        assertTrue(editor.state.formatState.bold)
        editor.type("there")
        editor.state.toggle(Bold)
        editor.type(" you")
        assertEquals("Hi **there** you", editor.state.markdown())
        assertTrue(editor.state.hasFormatting)
    }

    @Test
    fun `a style chosen at the caret is dropped when the caret moves`() {
        val editor = Editor("ab")
        editor.select(1)
        editor.state.toggle(Italic)
        assertTrue(editor.state.formatState.italic)
        editor.select(2)
        assertFalse(editor.state.formatState.italic)
        editor.type("c")
        assertEquals("abc", editor.state.markdown())
    }

    @Test
    fun `a composing word that the keyboard rewrites keeps its style`() {
        val editor = Editor("**helo**")
        editor.select(4)
        // Gboard replaces the whole composing word with its correction.
        editor.keyboard(0, 4, "hello")
        assertEquals("**hello**", editor.state.markdown())
    }

    @Test
    fun `typing is undone a word at a time, and after a pause`() {
        val editor = Editor()
        editor.type("one two")
        editor.now += 5_000
        editor.type(" three")
        assertEquals("one two three", editor.text)
        editor.state.undo()
        assertEquals("one two ", editor.text)
        editor.state.undo()
        assertEquals("one two", editor.text)
        editor.state.undo()
        assertEquals("one ", editor.text)
        editor.state.undo()
        assertEquals("", editor.text)
        assertFalse(editor.state.canUndo)
        editor.state.redo()
        editor.state.redo()
        assertEquals("one two", editor.text)
        assertTrue(editor.state.canRedo)
        editor.type("!")
        assertFalse(editor.state.canRedo)
    }

    @Test
    fun `a jump of the caret starts a new step`() {
        val editor = Editor()
        editor.type("ab")
        editor.select(0)
        editor.type("x")
        editor.state.undo()
        assertEquals("ab", editor.text)
    }

    @Test
    fun `every action is one step and undo brings back the formatting and the selection`() {
        val editor = Editor("one two")
        editor.select(0, 3)
        editor.state.toggle(Bold)
        editor.state.toggle(Italic)
        editor.state.setHeading(2)
        assertEquals("## ***one*** two", editor.state.markdown())
        editor.state.undo()
        assertEquals("***one*** two", editor.state.markdown())
        editor.state.undo()
        assertEquals("**one** two", editor.state.markdown())
        assertEquals(TextRange(0, 3), editor.state.selection)
        editor.state.redo()
        editor.state.redo()
        assertEquals("## ***one*** two", editor.state.markdown())
    }

    @Test
    fun `a paste is one step`() {
        val editor = Editor("a")
        editor.select(1)
        assertTrue(editor.state.pasteHtml("<p><b>bold</b> and <i>more</i></p><ul><li>item</li></ul>"))
        assertEquals("a**bold** and *more*\n\n- item", editor.state.markdown())
        editor.state.undo()
        assertEquals("a", editor.state.markdown())
    }

    @Test
    fun `a paste that passes the limit is refused, typing is not`() {
        val editor = Editor("abc", options = UiseRichTextEditorOptions(maxLength = 5))
        editor.select(3)
        assertFalse(editor.state.pastePlain("def"))
        assertEquals("abc", editor.text)
        assertTrue(editor.state.pastePlain("de"))
        editor.type("fgh")
        assertEquals("abcdefgh", editor.text)
        // Over the limit already, a paste that does not make the text longer still goes in.
        editor.select(0, 2)
        assertTrue(editor.state.pastePlain("x"))
        assertFalse(editor.state.insertText("😀"))
    }

    @Test
    fun `plain paste goes in as it is, markdown included`() {
        val editor = Editor()
        editor.state.pastePlain("**not bold**")
        assertEquals("**not bold**", editor.text)
        assertEquals("\\*\\*not bold\\*\\*", editor.state.markdown())
    }

    @Test
    fun `a mention replaces the query and is removed whole`() {
        val editor = Editor()
        editor.type("hi @an")
        val query = editor.state.query
        assertEquals(UiseEditorQuery('@', 3, "an"), query)
        assertTrue(editor.state.insertMention("Ann", "u1"))
        assertEquals("hi Ann ", editor.text)
        assertEquals("hi [Ann](app-mention:u1)", editor.state.markdown())
        assertNull(editor.state.query)
        editor.backspace()
        editor.backspace()
        assertEquals("hi ", editor.text)
        editor.state.undo()
        assertEquals("hi Ann", editor.text)
        assertEquals(TextRange(6), editor.state.selection)
        assertEquals(listOf(Mention("u1")), editor.state.richText.spans.map { it.style })
    }

    @Test
    fun `a dismissed query stays closed while it is typed and opens at another trigger`() {
        val editor = Editor()
        editor.type("@a")
        editor.state.dismissQuery()
        assertNull(editor.state.query)
        editor.type("b")
        assertNull(editor.state.query)
        editor.type(" @c")
        assertEquals(UiseEditorQuery('@', 4, "c"), editor.state.query)
    }

    @Test
    fun `an emoji goes in as text, after a mention when the caret is inside it`() {
        val editor = Editor("[Ann](app-mention:u1)")
        editor.select(1)
        assertTrue(editor.state.insertText("👍"))
        assertEquals("Ann👍", editor.text)
        editor.state.undo()
        assertEquals("Ann", editor.text)
    }

    @Test
    fun `mode switches keep the text in all six directions`() {
        val editor = Editor("**bold** and `code`")
        editor.state.switchMode(UiseEditingMode.Markdown)
        assertEquals("**bold** and `code`", editor.text)
        assertEquals(TextRange(editor.text.length), editor.state.selection)
        editor.state.switchMode(UiseEditingMode.Plain)
        assertEquals("**bold** and `code`", editor.text)
        editor.state.switchMode(UiseEditingMode.Formatted)
        assertEquals("bold and code", editor.text)
        assertEquals("**bold** and `code`", editor.state.markdown())
        editor.state.switchMode(UiseEditingMode.Plain)
        assertEquals("**bold** and `code`", editor.text)
        editor.state.switchMode(UiseEditingMode.Markdown)
        assertEquals("**bold** and `code`", editor.text)
        editor.state.switchMode(UiseEditingMode.Formatted)
        assertEquals("**bold** and `code`", editor.state.markdown())
        assertFalse(editor.state.canUndo)
    }

    @Test
    fun `outside the Formatted mode formatting does nothing, links go in as source in the Markdown mode`() {
        val editor = Editor("text", UiseEditingMode.Markdown)
        editor.select(0, 4)
        editor.state.toggle(Bold)
        editor.state.setHeading(1)
        editor.state.toggleList(numbered = false)
        assertEquals("text", editor.text)
        assertEquals(UiseRichTextFormatStateNone, editor.state.formatState)
        val request = editor.state.linkRequest()!!
        assertEquals("text", request.title)
        assertTrue(editor.state.insertLink(request, "example.com", request.title))
        assertEquals("[text](https://example.com)", editor.text)
        editor.state.switchMode(UiseEditingMode.Plain)
        assertNull(editor.state.linkRequest())
        assertFalse(editor.state.insertMention("Ann", "u1"))
        assertNull(editor.state.query)
    }

    @Test
    fun `the Plain mode asks for people and for tags`() {
        val editor = Editor("", UiseEditingMode.Plain)
        editor.type("hi @an")
        assertEquals(UiseEditorQuery('@', 3, "an"), editor.state.query)
        editor.type(" #ta")
        assertEquals(UiseEditorQuery('#', 7, "ta"), editor.state.query)
    }

    @Test
    fun `a tag replaces the query in every mode, with a space where it ends the line`() {
        for (mode in UiseEditingMode.entries) {
            val editor = Editor("", mode)
            editor.type("go #tr")
            assertTrue(editor.state.insertHashtag("travel"))
            assertEquals("go #travel ", editor.text)
            assertEquals(TextRange(11), editor.state.selection)
            assertNull(editor.state.query)
            editor.state.undo()
            assertEquals("go #tr", editor.text)
        }
    }

    @Test
    fun `a tag picked inside a sentence takes the whole word, adds no space and does not ask again`() {
        val editor = Editor("see #travel now", UiseEditingMode.Plain)
        editor.select(7)
        assertEquals(UiseEditorQuery('#', 4, "tr"), editor.state.query)
        assertTrue(editor.state.insertHashtag("#tree"))
        assertEquals("see #tree now", editor.text)
        assertEquals(TextRange(9), editor.state.selection)
        assertNull(editor.state.query)
        // More of the word is another question.
        editor.type("s")
        assertEquals(UiseEditorQuery('#', 4, "trees"), editor.state.query)
    }

    @Test
    fun `a dismissed tag stays closed in the Plain mode`() {
        val editor = Editor("", UiseEditingMode.Plain)
        editor.type("#a")
        editor.state.dismissQuery()
        editor.type("b")
        assertNull(editor.state.query)
        editor.type(" #c")
        assertEquals(UiseEditorQuery('#', 4, "c"), editor.state.query)
    }

    @Test
    fun `a tag over the limit does not go in`() {
        val editor = Editor("", options = UiseRichTextEditorOptions(maxLength = 5))
        editor.type("#tr")
        assertFalse(editor.state.insertHashtag("#travel"))
        assertEquals("#tr", editor.text)
    }

    @Test
    fun `a mention in the Markdown mode is its source`() {
        val editor = Editor("hi @a", UiseEditingMode.Markdown)
        assertTrue(editor.state.insertMention("Ann [x]", "u1"))
        assertEquals("hi [Ann \\[x\\]](app-mention:u1) ", editor.text)
    }

    @Test
    fun `clear empties the text and the history`() {
        val editor = Editor()
        editor.type("abc")
        editor.state.clear()
        assertEquals("", editor.text)
        assertFalse(editor.state.canUndo)
        assertTrue(editor.state.isEmpty)
        assertFalse(editor.state.hasFormatting)
    }

    @Test
    fun `load reads the text in the mode and starts the history again`() {
        val editor = Editor()
        editor.type("abc")
        editor.state.load("# Title\n\n- a\n- b")
        assertEquals("Title\na\nb", editor.text)
        assertEquals(listOf(Heading(1), Bullet(), Bullet()), editor.state.richText.lines.map { it.kind })
        assertFalse(editor.state.canUndo)
        editor.state.load("*raw*", UiseEditingMode.Plain)
        assertEquals("*raw*", editor.text)
        assertEquals(UiseEditingMode.Plain, editor.state.mode)
    }

    @Test
    fun `enter on an empty item leaves the list and backspace at the start of a heading takes it off`() {
        val editor = Editor("- a")
        editor.select(1)
        editor.type("\n")
        assertEquals(listOf(Bullet(), Bullet()), editor.state.richText.lines.map { it.kind })
        editor.type("\n")
        assertEquals("a\n", editor.text)
        assertEquals(UiseLineFormat(), editor.state.richText.lines[1])

        val heading = Editor("Intro\n\n# Title")
        heading.select(6)
        heading.backspace()
        assertEquals("Intro\nTitle", heading.text)
        assertEquals(UiseLineFormat(), heading.state.richText.lines[1])
        heading.backspace()
        assertEquals("IntroTitle", heading.text)
    }

    @Test
    fun `hasFormatting is what was applied, or text that markdown would change`() {
        assertFalse(Editor("just text\n\nand a blank line").state.hasFormatting)
        assertFalse(Editor("2 * 3 = 6", UiseEditingMode.Plain).state.hasFormatting)
        assertTrue(Editor("- item", UiseEditingMode.Plain).state.hasFormatting)
        assertTrue(Editor("**b**", UiseEditingMode.Markdown).state.hasFormatting)
        assertTrue(Editor("[Ann](app-mention:u1)").state.hasFormatting)
        assertTrue(Editor("```\ncode\n```").state.hasFormatting)
        assertFalse(Editor("   ").state.hasFormatting)
    }

    @Test
    fun `code at the caret takes off the emphasis chosen there`() {
        val editor = Editor()
        editor.state.toggle(Bold)
        editor.state.toggle(Code)
        editor.type("x")
        assertEquals("`x`", editor.state.markdown())
    }

    @Test
    fun `a text changed on the text field directly is taken as typing`() {
        val editor = Editor("**ab**")
        editor.state.textFieldState.edit { append("c") }
        assertEquals("**abc**", editor.state.markdown())
    }

    @Test
    fun `the saver keeps the text, its formatting, the mode and the selection`() {
        val editor = Editor("# T\n\n> - [x] **a** [l](https://x.y) [Ann](app-mention:u1)\n> 3. b\n\n- - -")
        editor.select(2, 4)
        val saver = UiseRichTextEditorState.saver(editor.state.options)
        val saved = with(saver) { androidx.compose.runtime.saveable.SaverScope { true }.save(editor.state) }!!
        val restored = saver.restore(saved)!!
        assertEquals(editor.state.richText, restored.richText)
        assertEquals(editor.state.mode, restored.mode)
        assertEquals(TextRange(2, 4), restored.selection)
        assertEquals(editor.state.markdown(), restored.markdown())
    }
}

private val UiseRichTextFormatStateNone = UiseRichFormatState()
