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
import com.decfile.uise.editor.UiseLineKind.Bullet
import com.decfile.uise.editor.UiseLineKind.Divider
import com.decfile.uise.editor.UiseLineKind.Heading
import com.decfile.uise.editor.UiseLineKind.Numbered
import com.decfile.uise.editor.UiseLineKind.Paragraph
import com.decfile.uise.editor.UiseRichStyle.Bold
import com.decfile.uise.editor.UiseRichStyle.Code
import com.decfile.uise.editor.UiseRichStyle.Italic
import com.decfile.uise.editor.UiseRichStyle.Link
import com.decfile.uise.editor.UiseRichStyle.Mention
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun rich(text: String, vararg spans: UiseRichSpan, lines: List<UiseLineFormat> = emptyList()) =
    UiseRichText(text, spans.toList(), lines)

private fun span(style: UiseRichStyle, start: Int, end: Int) = UiseRichSpan(style, start, end)

private fun line(kind: UiseLineKind = Paragraph, quote: Int = 0) = UiseLineFormat(kind, quote)

private fun caret(at: Int) = TextRange(at)

private fun type(
    text: UiseRichText,
    at: Int,
    what: String,
    pending: Set<UiseRichStyle>? = null,
) = userEdit(text, caret(at), at, at, what, pending)

private fun backspace(text: UiseRichText, at: Int) = userEdit(text, caret(at), at - 1, at, "", null)

class UiseRichTextEditsTest {
    @Test
    fun `lines follow the text`() {
        val text = UiseRichText("a\nb", lines = listOf(line(Bullet())))
        assertEquals(listOf(line(Bullet()), line()), text.lines)
        assertEquals(1, text.lineIndex(2))
        assertEquals(2, text.lineStart(1))
        assertEquals(1, text.lineEnd(0))
    }

    @Test
    fun `spans of one style join and stay inside the text`() {
        val text = rich("abcdef", span(Bold, 2, 9), span(Bold, 0, 2), span(Italic, 3, 3))
        assertEquals(listOf(span(Bold, 0, 6)), text.spans)
    }

    @Test
    fun `two mentions that touch stay two`() {
        val text = rich("abab", span(Mention("x"), 0, 2), span(Mention("x"), 2, 4))
        assertEquals(2, text.spans.size)
    }

    @Test
    fun `text typed after a bold word is bold`() {
        val text = rich("ab cd", span(Bold, 0, 2))
        assertEquals(listOf(span(Bold, 0, 3)), type(text, 2, "x").rich.spans)
    }

    @Test
    fun `text typed before a bold word is not`() {
        val text = rich("ab cd", span(Bold, 3, 5))
        assertEquals(listOf(span(Bold, 4, 6)), type(text, 3, "x").rich.spans)
    }

    @Test
    fun `the chosen formatting applies to what is typed next`() {
        val on = type(rich("ab"), 2, "c", pending = setOf(Bold))
        assertEquals(listOf(span(Bold, 2, 3)), on.rich.spans)
        val off = type(rich("ab", span(Bold, 0, 2)), 2, "c", pending = emptySet())
        assertEquals(listOf(span(Bold, 0, 2)), off.rich.spans)
    }

    @Test
    fun `a new line keeps the style, so typing goes on in it`() {
        val first = type(rich("ab", span(Bold, 0, 2)), 2, "\n")
        val second = type(first.rich, 3, "c")
        assertEquals(listOf(span(Bold, 0, 4)), second.rich.spans)
    }

    @Test
    fun `deleting inside a span shortens it and a replaced range keeps its style`() {
        val text = rich("abcdef", span(Bold, 1, 5))
        assertEquals(listOf(span(Bold, 1, 4)), backspace(text, 3).rich.spans)
        val replaced = userEdit(text, TextRange(1, 3), 1, 3, "XY", null)
        assertEquals(listOf(span(Bold, 1, 5)), replaced.rich.spans)
    }

    @Test
    fun `a composing word replaced by a longer one keeps its style`() {
        val text = rich("say hel", span(Bold, 4, 7))
        // An input method replaces the whole word it is composing.
        val edit = userEdit(text, caret(7), 4, 7, "hello", null)
        assertEquals("say hello", edit.rich.text)
        assertEquals(listOf(span(Bold, 4, 9)), edit.rich.spans)
        assertEquals(caret(9), edit.selection)
    }

    @Test
    fun `an autocorrected word keeps the style of what did not change`() {
        val text = rich("teh", span(Italic, 0, 3))
        val edit = userEdit(text, caret(3), 0, 3, "the", null)
        assertEquals("the", edit.rich.text)
        assertEquals(listOf(span(Italic, 0, 3)), edit.rich.spans)
    }

    @Test
    fun `a link does not take the text typed after it`() {
        val text = rich("go here", span(Link("https://a"), 3, 7))
        val after = type(text, 7, "x")
        assertEquals(listOf(span(Link("https://a"), 3, 7)), after.rich.spans)
        val inside = type(text, 5, "x")
        assertEquals(listOf(span(Link("https://a"), 3, 8)), inside.rich.spans)
    }

    @Test
    fun `typing over the whole link keeps the link`() {
        val text = rich("go here", span(Link("https://a"), 3, 7))
        val edit = userEdit(text, TextRange(3, 7), 3, 7, "there", null)
        assertEquals(listOf(span(Link("https://a"), 3, 8)), edit.rich.spans)
    }

    // --- Mentions, ME:4423-4580 ---

    private val mentioned = rich("hi @Ann there", span(Mention("u1"), 3, 7))

    @Test
    fun `backspace after or inside a mention removes it whole`() {
        for (at in listOf(7, 6, 5, 4)) {
            val edit = backspace(mentioned, at)
            assertEquals("at $at", "hi  there", edit.rich.text)
            assertEquals(caret(3), edit.selection)
            assertTrue(edit.rich.spans.isEmpty())
        }
    }

    @Test
    fun `backspace before a mention removes the character before it`() {
        val edit = backspace(mentioned, 3)
        assertEquals("hi@Ann there", edit.rich.text)
        assertEquals(listOf(span(Mention("u1"), 2, 6)), edit.rich.spans)
    }

    @Test
    fun `forward delete at a mention removes it whole`() {
        val edit = userEdit(mentioned, caret(3), 3, 4, "", null)
        assertEquals("hi  there", edit.rich.text)
    }

    @Test
    fun `a selection that cuts a mention takes the whole of it`() {
        val edit = userEdit(mentioned, TextRange(1, 5), 1, 5, "X", null)
        assertEquals("hX there", edit.rich.text)
        assertTrue(edit.rich.spans.isEmpty())
    }

    @Test
    fun `typing or enter inside a mention goes after it`() {
        val typed = type(mentioned, 5, "x")
        assertEquals("hi @Annx there", typed.rich.text)
        assertEquals(listOf(span(Mention("u1"), 3, 7)), typed.rich.spans)
        assertEquals(caret(8), typed.selection)
        val entered = type(mentioned, 5, "\n")
        assertEquals("hi @Ann\n there", entered.rich.text)
    }

    // --- Lists, quotes and headings ---

    @Test
    fun `enter in a list makes the next item and a task starts unchecked`() {
        val text = UiseRichText("one", lines = listOf(line(Bullet(checked = true), quote = 1)))
        val edit = type(text, 3, "\n")
        assertEquals(listOf(line(Bullet(checked = true), 1), line(Bullet(checked = false), 1)), edit.rich.lines)
    }

    @Test
    fun `enter on an empty item steps out of the list`() {
        val nested = UiseRichText("a\n", lines = listOf(line(Bullet()), line(Bullet(level = 1))))
        val once = type(nested, 2, "\n")
        assertEquals("a\n", once.rich.text)
        assertEquals(line(Bullet()), once.rich.lines[1])
        val twice = type(once.rich, 2, "\n")
        assertEquals(line(), twice.rich.lines[1])
        assertEquals(caret(2), twice.selection)
    }

    @Test
    fun `enter on an empty quote line leaves the quote`() {
        val text = UiseRichText("q\n", lines = listOf(line(quote = 1), line(quote = 1)))
        val edit = type(text, 2, "\n")
        assertEquals("q\n", edit.rich.text)
        assertEquals(listOf(line(quote = 1), line()), edit.rich.lines)
    }

    @Test
    fun `backspace at the start of a formatted line takes the format off first`() {
        val text = UiseRichText("a\nb", lines = listOf(line(), line(Numbered())))
        val edit = backspace(text, 2)
        assertEquals("a\nb", edit.rich.text)
        assertEquals(line(), edit.rich.lines[1])
        val again = backspace(edit.rich, 2)
        assertEquals("ab", again.rich.text)
    }

    @Test
    fun `deleting a whole first line keeps the format of the rest`() {
        val text = UiseRichText("title\nitem", lines = listOf(line(Heading(1)), line(Bullet())))
        val edit = userEdit(text, TextRange(0, 6), 0, 6, "", null)
        assertEquals("item", edit.rich.text)
        assertEquals(listOf(line(Bullet())), edit.rich.lines)
    }

    @Test
    fun `enter after a heading writes ordinary text`() {
        val text = UiseRichText("Title", lines = listOf(line(Heading(2))))
        assertEquals(listOf(line(Heading(2)), line()), type(text, 5, "\n").rich.lines)
        assertEquals(listOf(line(), line(Heading(2))), type(text, 0, "\n").rich.lines)
        assertEquals(listOf(line(Heading(2)), line(Heading(2))), type(text, 2, "\n").rich.lines)
    }

    @Test
    fun `text typed on a divider makes it a paragraph`() {
        val text = UiseRichText("", lines = listOf(line(Divider)))
        assertEquals(listOf(line()), type(text, 0, "x").rich.lines)
    }

    @Test
    fun `lists are toggled for the selected lines, not the line a selection ends before`() {
        val text = UiseRichText("a\nb\nc")
        val list = toggleList(text, TextRange(0, 4), numbered = false)
        assertEquals(listOf(line(Bullet()), line(Bullet()), line()), list.lines)
        assertEquals(text.lines, toggleList(list, TextRange(0, 4), numbered = false).lines)
        assertEquals(line(Numbered()), toggleList(list, caret(0), numbered = true).lines[0])
    }

    @Test
    fun `indent steps lists, leaves them at the first level and steps quotes`() {
        val list = UiseRichText("a\nb", lines = listOf(line(Bullet()), line(Bullet())))
        assertEquals(line(Bullet(1)), indent(list, caret(2), 1).lines[1])
        assertEquals(line(), indent(list, caret(0), -1).lines[0])
        // An item goes at most one level below the item above it: markdown could not say more.
        assertEquals(line(Bullet()), indent(list, caret(0), 1).lines[0])
        assertEquals(line(Bullet(1)), indent(indent(list, caret(2), 1), caret(2), 1).lines[1])
        val count = MAX_LIST_LEVEL + 2
        val stairs = UiseRichText(List(count) { "x" }.joinToString("\n"), lines = List(count) { line(Bullet(minOf(it, MAX_LIST_LEVEL))) })
        assertEquals(MAX_LIST_LEVEL, (stairs.lines.last().kind as Bullet).level)
        val deep = indent(stairs, caret(stairs.lineStart(count - 1)), 1)
        assertEquals(MAX_LIST_LEVEL, (deep.lines.last().kind as Bullet).level)

        val quote = toggleQuote(UiseRichText("q"), caret(0))
        assertEquals(1, quote.lines[0].quote)
        var deeper = quote
        repeat(10) { deeper = indent(deeper, caret(0), 1) }
        assertEquals(MAX_QUOTE_LEVEL, deeper.lines[0].quote)
        assertEquals(0, toggleQuote(deeper, caret(0)).lines[0].quote)
    }

    @Test
    fun `numbers count along a list and over nested items`() {
        val numbers =
            listNumbers(
                listOf(
                    line(Numbered(start = 3)),
                    line(Numbered(level = 1)),
                    line(Bullet(level = 1)),
                    line(Numbered()),
                    line(),
                    line(Numbered()),
                ),
            )
        assertEquals(listOf(3, 1, -1, 4, -1, 1), numbers.toList())
    }

    // --- Inline styles ---

    @Test
    fun `a style toggles over a selection`() {
        val text = rich("abcdef", span(Bold, 0, 2))
        val on = toggleStyle(text, 0, 6, Bold)
        assertEquals(listOf(span(Bold, 0, 6)), on.spans)
        assertTrue(toggleStyle(on, 0, 6, Bold).spans.isEmpty())
        assertEquals(listOf(span(Bold, 0, 1), span(Bold, 4, 6)), toggleStyle(on, 1, 4, Bold).spans)
    }

    @Test
    fun `code takes the emphasis off and emphasis skips code`() {
        val bold = rich("abcdef", span(Bold, 0, 6), span(Italic, 0, 6))
        val coded = toggleStyle(bold, 2, 4, Code)
        assertFalse(hasStyle(coded, 2, 4, Bold))
        assertTrue(hasStyle(coded, 2, 4, Code))
        val again = toggleStyle(coded, 0, 6, Italic)
        assertTrue(again.spans.none { it.style == Italic })
        assertEquals(listOf(span(Code, 2, 4)), toggleStyle(rich("abcdef", span(Code, 2, 4)), 0, 6, Bold).spans.filter { it.style == Code })
        assertEquals(
            listOf(span(Bold, 0, 2), span(Bold, 4, 6)),
            toggleStyle(rich("abcdef", span(Code, 2, 4)), 0, 6, Bold).spans.filter { it.style == Bold },
        )
    }

    @Test
    fun `code does not go over a mention`() {
        val coded = toggleStyle(mentioned, 0, 13, Code)
        assertEquals(listOf(span(Code, 0, 3), span(Code, 7, 13)), coded.spans.filter { it.style == Code })
    }

    @Test
    fun `chosen formatting toggles, and code and emphasis push each other out`() {
        assertEquals(setOf(Bold), togglePending(emptySet(), Bold))
        assertEquals(emptySet<UiseRichStyle>(), togglePending(setOf(Bold), Bold))
        assertEquals(setOf(Code), togglePending(setOf(Bold, Italic), Code))
        assertEquals(setOf(Italic), togglePending(setOf(Code), Italic))
    }

    @Test
    fun `clear formatting resets whole lines but keeps mentions`() {
        val text =
            rich(
                "hi @Ann there",
                span(Bold, 0, 2),
                span(Link("https://a"), 8, 13),
                span(Mention("u1"), 3, 7),
                lines = listOf(line(Bullet(), 2)),
            )
        val cleared = clearFormatting(text, caret(1))
        assertEquals(listOf(line()), cleared.lines)
        assertEquals(listOf(span(Mention("u1"), 3, 7)), cleared.spans)
    }

    // --- Blocks ---

    @Test
    fun `a code block goes on an empty line, or below a line with text, its placeholder selected`() {
        val empty = insertCodeBlock(UiseRichText(""), caret(0), "code here")
        assertEquals("```\ncode here\n```", empty.rich.text)
        assertEquals(TextRange(4, 13), empty.selection)
        val below =
            insertCodeBlock(UiseRichText("ab", lines = listOf(line(Bullet()))), caret(1), "x")
        assertEquals("ab\n```\nx\n```", below.rich.text)
        assertEquals(listOf(line(Bullet()), line(), line(), line()), below.rich.lines)
        assertEquals(TextRange(7, 8), below.selection)
    }

    @Test
    fun `a divider splits the line and the caret goes below it`() {
        val split = insertDivider(UiseRichText("abcd"), caret(2))
        assertEquals("ab\n\ncd", split.rich.text)
        assertEquals(listOf(line(), line(Divider), line()), split.rich.lines)
        assertEquals(caret(4), split.selection)
        val empty = insertDivider(UiseRichText(""), caret(0))
        assertEquals(listOf(line(Divider), line()), empty.rich.lines)
        assertEquals(caret(1), empty.selection)
    }

    @Test
    fun `fences are found as the desktop finds them`() {
        val text = UiseRichText("````\n```\ncode\n`````\nafter\n~~~kotlin\nx")
        assertEquals(
            listOf(
                UiseFenceRole.Open,
                UiseFenceRole.Inside,
                UiseFenceRole.Inside,
                UiseFenceRole.Close,
                UiseFenceRole.None,
                UiseFenceRole.Open,
                UiseFenceRole.Inside,
            ),
            uiseFenceRoles(text),
        )
        assertEquals(listOf(UiseFenceRole.None), uiseFenceRoles(UiseRichText("```a`b")))
        assertEquals(listOf(UiseFenceRole.None), uiseFenceRoles(UiseRichText("    ```")))
    }

    @Test
    fun `a block of code in a quote ends with the quote`() {
        val text = UiseRichText("```\nx\ny", lines = listOf(line(quote = 1), line(quote = 1), line()))
        assertEquals(listOf(UiseFenceRole.Open, UiseFenceRole.Inside, UiseFenceRole.None), uiseFenceRoles(text))
    }

    // --- Links ---

    @Test
    fun `addresses get a scheme as on the desktop`() {
        assertEquals("https://example.com", normalizeLinkHref(" example.com "))
        assertEquals("https://host:80", normalizeLinkHref("host:80"))
        assertEquals("https://x.y/z", normalizeLinkHref("//x.y/z"))
        assertEquals("mailto:a@b.cd", normalizeLinkHref("a@b.cd"))
        assertEquals("tel:+1", normalizeLinkHref("tel:+1"))
        assertEquals("ftp://h", normalizeLinkHref("ftp://h"))
        assertEquals("", normalizeLinkHref("  "))
    }

    @Test
    fun `editing a link takes the whole of it`() {
        val text = rich("go here now", span(Link("https://a"), 3, 7))
        assertEquals(UiseLinkRequest("here", "https://a", 3, 7), linkRequest(text, caret(5)))
        assertEquals(UiseLinkRequest("go", null, 0, 2), linkRequest(text, TextRange(0, 2)))
    }

    @Test
    fun `a new link replaces the range and the next text is outside it`() {
        val edit = insertLink(rich("see x now"), 4, 5, "a.org", "")!!
        assertEquals("see a.org now", edit.rich.text)
        assertEquals(listOf(span(Link("https://a.org"), 4, 9)), edit.rich.spans)
        assertEquals(listOf(span(Link("https://a.org"), 4, 9)), type(edit.rich, 9, "s").rich.spans)
    }

    @Test
    fun `no link in code or across a mention, and remove link leaves mentions`() {
        assertNull(linkRequest(UiseRichText("```\nab"), caret(5)))
        assertNull(insertLink(mentioned, 3, 7, "a.org", "x"))
        val both = rich("ab @Ann", span(Link("https://a"), 0, 2), span(Mention("u1"), 3, 7))
        assertEquals(listOf(span(Mention("u1"), 3, 7)), removeLink(both, TextRange(0, 7)).spans)
    }

    // --- Mentions insertion and queries ---

    @Test
    fun `a query starts a word and ends at a space`() {
        assertEquals(UiseEditorQuery('@', 3, "An"), editorQuery(UiseRichText("hi @An"), caret(6)))
        assertNull(editorQuery(UiseRichText("a@An"), caret(4)))
        assertNull(editorQuery(UiseRichText("@An x"), caret(5)))
        assertNull(editorQuery(UiseRichText("@@"), caret(2)))
        assertNull(editorQuery(UiseRichText("@" + "a".repeat(65)), caret(66)))
        assertEquals(UiseEditorQuery('#', 0, "Tag_1"), editorQuery(UiseRichText("#Tag_1"), caret(6)))
        assertNull(editorQuery(UiseRichText("c#x"), caret(3)))
        assertNull(editorQuery(UiseRichText("```\n@a"), caret(6)))
        assertNull(editorQuery(rich("@a", span(Code, 0, 2)), caret(2)))
    }

    @Test
    fun `a dismissed query stays closed until another starts`() {
        val latch = UiseQueryLatch()
        val first = UiseEditorQuery('@', 0, "a")
        latch.dismiss(first)
        assertNull(latch.filter(first.copy(prefix = "ab")))
        latch.update(first.copy(prefix = "ab"))
        latch.update(null)
        assertNull(latch.filter(null))
        assertNull(latch.filter(first))
        val other = UiseEditorQuery('@', 5, "")
        assertEquals(other, latch.filter(other))
        latch.update(other)
        assertEquals(first, latch.filter(first))
    }

    @Test
    fun `a mention replaces the query and a space follows it`() {
        val text = UiseRichText("hi @An")
        val query = editorQuery(text, caret(6))
        val edit = insertMention(text, caret(6), query, "@Ann Lee", "u1", trailingSpace = true)!!
        assertEquals("hi @Ann Lee ", edit.rich.text)
        assertEquals(listOf(span(Mention("u1"), 3, 11)), edit.rich.spans)
        assertEquals(caret(12), edit.selection)
        val before = UiseRichText("@A x")
        val kept = insertMention(before, caret(2), editorQuery(before, caret(2)), "Ann", "u1", trailingSpace = true)!!
        assertEquals("Ann x", kept.rich.text)
    }

    @Test
    fun `a tag keeps the emphasis of the word it replaces and takes no link`() {
        val text = rich("#tr", span(Bold, 0, 3))
        val edit = insertHashtag(text, caret(3), editorQuery(text, caret(3)), "#travel", trailingSpace = true)!!
        assertEquals("#travel ", edit.rich.text)
        assertEquals(listOf(span(Bold, 0, 8)), edit.rich.spans)
        val linked = rich("site #a", span(Link("https://a"), 0, 4))
        val after = insertHashtag(linked, caret(7), editorQuery(linked, caret(7)), "#apple", trailingSpace = false)!!
        assertEquals("site #apple", after.rich.text)
        assertEquals(listOf(span(Link("https://a"), 0, 4)), after.rich.spans)
    }

    @Test
    fun `a tag takes the selection, and ends a line that another follows`() {
        val chosen = UiseRichText("a word b")
        assertEquals("a #x b", insertHashtag(chosen, TextRange(2, 6), null, "#x", trailingSpace = true)!!.rich.text)
        val lines = UiseRichText("#a\nnext")
        assertEquals("#ab \nnext", insertHashtag(lines, caret(2), editorQuery(lines, caret(2)), "#ab", trailingSpace = true)!!.rich.text)
    }

    @Test
    fun `no tag in code, a link or a mention, or with a space`() {
        assertNull(insertHashtag(UiseRichText("```\n"), caret(4), null, "#a", false))
        assertNull(insertHashtag(rich("abcd", span(Link("https://a"), 0, 4)), caret(2), null, "#a", false))
        assertNull(insertHashtag(mentioned, caret(5), null, "#a", false))
        assertNull(insertHashtag(UiseRichText(""), caret(0), null, "#a b", false))
        assertNull(insertHashtag(UiseRichText(""), caret(0), null, "#", false))
    }

    @Test
    fun `no mention in code, a link or a mention, or for a target with a space`() {
        assertNull(insertMention(UiseRichText("```\n"), caret(4), null, "A", "u1", false))
        assertNull(insertMention(rich("abcd", span(Link("https://a"), 0, 4)), caret(2), null, "A", "u1", false))
        assertNull(insertMention(mentioned, caret(5), null, "A", "u1", false))
        assertNull(insertMention(UiseRichText(""), caret(0), null, "A", "u 1", false))
    }

    @Test
    fun `an emoji inside a mention goes after it`() {
        val edit = insertText(mentioned, caret(5), "😀", null)
        assertEquals("hi @Ann😀 there", edit.rich.text)
    }

    @Test
    fun `an edit does not split a pair of surrogates`() {
        val text = UiseRichText("a😀")
        val edit = userEdit(text, caret(3), 1, 3, "😁", null)
        assertEquals("a😁", edit.rich.text)
    }

    // --- Format state ---

    @Test
    fun `the state follows the caret and the selection`() {
        val text = rich("abc", span(Bold, 0, 2), lines = listOf(line(Numbered(level = 1))))
        val state = formatState(text, caret(2), null)
        // A first item has no item above to go under.
        assertTrue(state.bold && state.numberedList && !state.canIndent && state.canOutdent)
        val list = rich("a\nb", lines = listOf(line(Numbered()), line(Numbered())))
        assertTrue(formatState(list, caret(3), null).canIndent)
        assertFalse(formatState(indent(list, caret(3), 1), caret(3), null).canIndent)
        assertFalse(formatState(text, TextRange(0, 3), null).bold)
        assertFalse(formatState(text, caret(2), emptySet()).bold)
        assertTrue(formatState(text, caret(0), setOf(Italic)).italic)
    }
}
