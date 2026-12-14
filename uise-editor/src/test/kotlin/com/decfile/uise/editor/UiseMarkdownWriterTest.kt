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
import com.decfile.uise.editor.UiseRichStyle.Bold
import com.decfile.uise.editor.UiseRichStyle.Code
import com.decfile.uise.editor.UiseRichStyle.Italic
import com.decfile.uise.editor.UiseRichStyle.Link
import com.decfile.uise.editor.UiseRichStyle.Mention
import com.decfile.uise.editor.UiseRichStyle.Strikethrough
import com.decfile.uise.editor.UiseRichStyle.Underline
import org.junit.Assert.assertEquals
import org.junit.Test

private const val SCHEME = "app-mention"

private fun span(style: UiseRichStyle, start: Int, end: Int) = UiseRichSpan(style, start, end)

private fun line(kind: UiseLineKind = Paragraph, quote: Int = 0, continues: Boolean = false) =
    UiseLineFormat(kind, quote, continues)

private fun md(text: String, vararg spans: UiseRichSpan, lines: List<UiseLineFormat> = emptyList()) =
    uiseWriteMarkdown(UiseRichText(text, spans.toList(), lines), SCHEME)

/** Each test names the desktop rule it follows: `MW` is `src/markdownwriter.cpp`, `ME` `src/messageeditor.cpp`. */
class UiseMarkdownWriterTest {
    @Test
    fun `emphasis delimiters as on the desktop, MW 739-758`() {
        assertEquals("**b** *i* _u_ ~~s~~", md("b i u s", span(Bold, 0, 1), span(Italic, 2, 3), span(Underline, 4, 5), span(Strikethrough, 6, 7)))
    }

    @Test
    fun `markers nest, the longer style outside, ME 625-701`() {
        assertEquals("**ab *cd***", md("ab cd", span(Bold, 0, 5), span(Italic, 3, 5)))
        assertEquals("*ab **cd** ef*", md("ab cd ef", span(Italic, 0, 8), span(Bold, 3, 5)))
        // Overlapping runs are closed and opened again.
        assertEquals("**ab *cd*** *ef*", md("ab cd ef", span(Bold, 0, 5), span(Italic, 3, 8)))
    }

    @Test
    fun `space is kept out of a styled run, ME 1309-1413`() {
        assertEquals("**a** b", md("a b", span(Bold, 0, 2)))
        assertEquals("a **b**", md("a b", span(Bold, 1, 3)))
    }

    @Test
    fun `code spans, MW 66-91 and 726-732`() {
        assertEquals("`x`", md("x", span(Code, 0, 1)))
        assertEquals("``a`b``", md("a`b", span(Code, 0, 3)))
        assertEquals("`` `x ``", md("`x", span(Code, 0, 2)))
        // Spaces at both ends would be stripped by markdown, and spaces in code at the ends of a line stay.
        assertEquals("`  a  `", md(" a ", span(Code, 0, 3)))
        // Unlike the desktop, nothing inside code is escaped: a backslash in code is shown as it is.
        assertEquals("`*a\\b*`", md("*a\\b*", span(Code, 0, 5)))
    }

    @Test
    fun `code takes no emphasis, but emphasis goes on around it, MW 735`() {
        assertEquals("**a `b` c**", md("a b c", span(Bold, 0, 2), span(Code, 2, 3), span(Bold, 3, 5)))
        assertEquals("**a** `b`", md("a b", span(Bold, 0, 3), span(Code, 2, 3)))
    }

    @Test
    fun `text is escaped where markdown would read syntax`() {
        assertEquals("1\\. x", md("1. x"))
        assertEquals("12\\) x", md("12) x"))
        assertEquals("1.5 x", md("1.5 x"))
        assertEquals("\\# x", md("# x"))
        assertEquals("\\> q", md("> q"))
        assertEquals("\\- x", md("- x"))
        assertEquals("\\+ x", md("+ x"))
        assertEquals("\\===", md("==="))
        assertEquals("a\\*b_c\\~d", md("a*b_c~d"))
        assertEquals("snake_case", md("snake_case"))
        assertEquals("\\_x\\_", md("_x_"))
        assertEquals("\\&amp; & a&b", md("&amp; & a&b"))
        assertEquals("\\<b> a\\|b \\[x\\](y) \\` \\\\", md("<b> a|b [x](y) ` \\"))
        assertEquals("a > b - c # d", md("a > b - c # d"))
    }

    @Test
    fun `a heading escapes a closing run of hashes`() {
        assertEquals("## C\\#", md("C#", lines = listOf(line(Heading(2)))))
        assertEquals("# Title\n\ntext", md("Title\ntext", lines = listOf(line(Heading(1)))))
    }

    @Test
    fun `lists, MW 505-579`() {
        val lines =
            listOf(
                line(Bullet()),
                line(Bullet(1)),
                line(Bullet(1, checked = true)),
                line(Numbered(0, start = 9)),
                line(Numbered(1)),
                line(Numbered(0)),
            )
        assertEquals(
            "- a\n  - b\n  - [x] c\n9. d\n   1. e\n10. f",
            md("a\nb\nc\nd\ne\nf", lines = lines),
        )
    }

    @Test
    fun `a continued item is indented to its text, and a blank line ends the deeper items before it`() {
        val lines = listOf(line(Bullet()), line(Bullet(), continues = true), line(Bullet(1)), line(Bullet(), continues = true))
        assertEquals("- a\n  b\n  - c\n\n  d", md("a\nb\nc\nd", lines = lines))
    }

    @Test
    fun `a level deeper than one below the item above is written one below`() {
        assertEquals("- a\n  - b", md("a\nb", lines = listOf(line(Bullet()), line(Bullet(3)))))
    }

    @Test
    fun `quotes, with a quoted blank line between their blocks, MW 463-504`() {
        val lines = listOf(line(quote = 1), line(quote = 1), line(Bullet(), 1), line(quote = 2), line())
        assertEquals("> a\n> b\n>\n> - c\n>\n> > d\n\ne", md("a\nb\nc\nd\ne", lines = lines))
    }

    @Test
    fun `blocks of code are written as they are, and an open one is closed, ME 703-777`() {
        assertEquals("```kotlin\nval *a* = 1\n\n```", md("```kotlin\nval *a* = 1\n\n```"))
        assertEquals("a\n\n~~~~\n# x\n~~~~", md("a\n~~~~\n# x"))
        assertEquals("> ```\n> x\n> ```\n\ny", md("```\nx\ny", lines = listOf(line(quote = 1), line(quote = 1), line())))
    }

    @Test
    fun `a divider, ME 7325-7365`() {
        assertEquals("a\n\n- - -\n\nb", md("a\n\nb", lines = listOf(line(), line(Divider), line())))
    }

    @Test
    fun `blank lines are kept, trailing ones dropped, ME 153-175`() {
        assertEquals("a\n\u200B\nb", md("a\n\nb"))
        assertEquals("\u200B\na", md("\na\n\n  "))
        assertEquals("- \u200B", md("", lines = listOf(line(Bullet()))))
    }

    @Test
    fun `leading spaces are kept as no-break spaces, trailing ones dropped`() {
        assertEquals("\u00A0\u00A0a", md("  a  "))
        assertEquals("\u00A0\u00A0\u00A0\u00A0code", md("    code"))
    }

    @Test
    fun `links and mentions, MW 195-226`() {
        assertEquals("[text](https://a.b)", md("text", span(Link("https://a.b"), 0, 4)))
        assertEquals("<https://a.b>", md("https://a.b", span(Link("https://a.b"), 0, 11)))
        assertEquals("[w](<https://a.b/(c)>)", md("w", span(Link("https://a.b/(c)"), 0, 1)))
        assertEquals("[w](https://a.b/?x=1\\&amp;y)", md("w", span(Link("https://a.b/?x=1&amp;y"), 0, 1)))
        assertEquals("hi [@Ann](app-mention:u1)", md("hi @Ann", span(Mention("u1"), 3, 7)))
        assertEquals("hi @Ann", uiseWriteMarkdown(UiseRichText("hi @Ann", listOf(span(Mention("u1"), 3, 7)))))
        assertEquals("**[a](https://x.y) b**", md("a b", span(Bold, 0, 3), span(Link("https://x.y"), 0, 1)))
        assertEquals("[a **b**](https://x.y)", md("a b", span(Bold, 2, 3), span(Link("https://x.y"), 0, 3)))
        assertEquals("\\![a](https://x.y)", md("!a", span(Link("https://x.y"), 1, 2)))
    }

    @Test
    fun `a style markdown cannot express in its place is left out there`() {
        val writer = UiseMarkdownWriter(SCHEME)
        // An underscore inside a word does not make an underline.
        assertEquals("ab", writer.write(UiseRichText("ab", listOf(span(Underline, 1, 2))), fences = true))
        assertEquals(1, writer.dropped)
        // An asterisk inside a word does.
        assertEquals("a*b*", md("ab", span(Italic, 1, 2)))
    }

    @Test
    fun `plain text is escaped line by line, fences included`() {
        assertEquals("\\`\\`\\`\n\\*x\\*\n\u200B\n\\# y", uiseEscapeMarkdown("```\n*x*\n\n# y"))
    }
}
