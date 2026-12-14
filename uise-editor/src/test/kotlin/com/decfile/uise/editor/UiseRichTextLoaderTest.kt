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

import com.decfile.uise.editor.UiseLineKind.Bullet
import com.decfile.uise.editor.UiseLineKind.Divider
import com.decfile.uise.editor.UiseLineKind.Heading
import com.decfile.uise.editor.UiseLineKind.Numbered
import com.decfile.uise.editor.UiseLineKind.Paragraph
import com.decfile.uise.editor.UiseLineKind.Raw
import com.decfile.uise.editor.UiseRichStyle.Bold
import com.decfile.uise.editor.UiseRichStyle.Code
import com.decfile.uise.editor.UiseRichStyle.Italic
import com.decfile.uise.editor.UiseRichStyle.Link
import com.decfile.uise.editor.UiseRichStyle.Mention
import com.decfile.uise.editor.UiseRichStyle.Underline
import org.junit.Assert.assertEquals
import org.junit.Test

private const val SCHEME = "app-mention"

private fun load(markdown: String) = uiseRichTextFromMarkdown(markdown, SCHEME)

private fun span(style: UiseRichStyle, start: Int, end: Int) = UiseRichSpan(style, start, end)

private fun line(kind: UiseLineKind = Paragraph, quote: Int = 0, continues: Boolean = false) =
    UiseLineFormat(kind, quote, continues)

class UiseRichTextLoaderTest {
    @Test
    fun `inline styles, with underscores as underline`() {
        val rich = load("**b** *i* _u_ __u2__ ~~s~~ `c`")
        assertEquals("b i u u2 s c", rich.text)
        assertEquals(
            listOf(
                span(Bold, 0, 1),
                span(Italic, 2, 3),
                span(Underline, 4, 5),
                span(Underline, 6, 8),
                span(UiseRichStyle.Strikethrough, 9, 10),
                span(Code, 11, 12),
            ),
            rich.spans,
        )
    }

    @Test
    fun `emphasis around code goes on either side of it`() {
        val rich = load("**a `b` c**")
        assertEquals(listOf(span(Bold, 0, 2), span(Code, 2, 3), span(Bold, 3, 5)), rich.spans)
    }

    @Test
    fun `every line break is a line, and a zero-width space line is an empty one`() {
        val rich = load("a\nb\n\u200B\nc\n\nd")
        assertEquals("a\nb\n\nc\nd", rich.text)
        assertEquals(List(5) { line() }, rich.lines)
    }

    @Test
    fun `links and mentions, and links the messages do not show stay text`() {
        val rich = load("[x](https://a.b) [@Ann](app-mention:u1) [y](javascript:z) <https://c.d>")
        assertEquals("x @Ann y https://c.d", rich.text)
        assertEquals(
            listOf(span(Link("https://a.b"), 0, 1), span(Mention("u1"), 2, 6), span(Link("https://c.d"), 9, 20)),
            rich.spans,
        )
        // An address in the text is no link in the editor: the message finds it when it is shown.
        assertEquals(emptyList<UiseRichSpan>(), load("see https://e.f").spans)
    }

    @Test
    fun `headings, quotes and dividers`() {
        val rich = load("# One\n\n> q\n> > deep\n\n---\n\n#### Four")
        assertEquals("One\nq\ndeep\n\nFour", rich.text)
        assertEquals(
            listOf(line(Heading(1)), line(quote = 1), line(quote = 2), line(Divider), line(Heading(4))),
            rich.lines,
        )
    }

    @Test
    fun `lists keep their start, tasks, nesting and the lines that continue an item`() {
        val rich = load("3. a\n   b\n   - [x] c\n4. d\n\n   e")
        assertEquals("a\nb\nc\nd\ne", rich.text)
        assertEquals(
            listOf(
                line(Numbered(0, start = 3)),
                line(Numbered(0), continues = true),
                line(Bullet(1, checked = true)),
                line(Numbered(0)),
                line(Numbered(0), continues = true),
            ),
            rich.lines,
        )
    }

    @Test
    fun `a block of code becomes fences longer than any run in it, ME 1476-1520`() {
        assertEquals("```kotlin\nval a = 1\n```", load("```kotlin\nval a = 1\n```").text)
        assertEquals("````\n```\nx\n````", load("````\n```\nx\n````").text)
        assertEquals("```\nindented\n```", load("    indented").text)
        val quoted = load("> ```\n> x\n> ```")
        assertEquals(listOf(line(quote = 1), line(quote = 1), line(quote = 1)), quoted.lines)
    }

    @Test
    fun `code in a list item becomes inline code of the item`() {
        val rich = load("- a\n\n  ```\n  x\n  ```")
        assertEquals("a\nx", rich.text)
        assertEquals(listOf(span(Code, 2, 3)), rich.spans)
        assertEquals(line(Bullet(), continues = true), rich.lines[1])
    }

    @Test
    fun `a table is kept as its source`() {
        val rich = load("| a | **b** |\n|:-|-:|\n| c\\|d | e |")
        assertEquals("| a | **b** |\n| --- | --- |\n| c\\|d | e |", rich.text)
        assertEquals(List(3) { line(Raw) }, rich.lines)
    }

    @Test
    fun `an image is its description, linked to it`() {
        val rich = load("![a cat](https://img.x/cat.png)")
        assertEquals("a cat", rich.text)
        assertEquals(listOf(span(Link("https://img.x/cat.png"), 0, 5)), rich.spans)
    }

    @Test
    fun `html stays text`() {
        assertEquals("a <b>c</b>", load("a <b>c</b>").text)
    }

    @Test
    fun `a long text is loaded whole`() {
        val text = (1..800).joinToString("\n\n") { "- item $it" }
        val rich = load(text)
        assertEquals(800, rich.lines.size)
        assertEquals(line(Bullet()), rich.lines.last())
    }

    @Test
    fun `the editor's own output loads back as it was`() {
        val rich =
            UiseRichText(
                "Title\nhi @Ann, see link\n\nitem\ncode",
                listOf(span(Mention("u1"), 9, 13), span(Link("https://x.y"), 19, 23), span(Italic, 15, 18)),
                listOf(line(Heading(2)), line(quote = 1), line(quote = 1), line(Bullet()), line(Bullet(), continues = true)),
            )
        assertEquals(rich, load(uiseWriteMarkdown(rich, SCHEME)))
    }
}
