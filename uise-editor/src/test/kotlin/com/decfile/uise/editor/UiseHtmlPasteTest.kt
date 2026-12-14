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

private fun paste(html: String) = uiseRichTextFromHtml(html, "app-mention")

private fun span(style: UiseRichStyle, start: Int, end: Int) = UiseRichSpan(style, start, end)

private fun line(kind: UiseLineKind = Paragraph, quote: Int = 0, continues: Boolean = false) =
    UiseLineFormat(kind, quote, continues)

/** What a browser, an online office suite and a mail client put on the clipboard, shortened. */
class UiseHtmlPasteTest {
    @Test
    fun `a page copied from a browser`() {
        val html =
            """<meta charset='utf-8'><h2 style="color: rgb(0, 0, 0);">Release notes</h2>
            <p style="font-size: 16px;">Sync is <b>faster</b>, see <a href="https://x.y/notes">the notes</a>.</p>
            <ul><li>one</li><li>two<ul><li>nested</li></ul></li></ul>
            <ol><li>first</li><li>second</li></ol>
            <blockquote><p>Quoted &amp; <em>wise</em></p></blockquote>
            <pre><code class="lang-kotlin">fun a() {
                return 1
            }</code></pre><hr><p>end</p>"""
        val rich = paste(html)
        assertEquals(
            "Release notes\nSync is faster, see the notes.\none\ntwo\nnested\nfirst\nsecond\nQuoted & wise\n" +
                "```\nfun a() {\n                return 1\n            }\n```\n\nend",
            rich.text,
        )
        assertEquals(
            listOf(
                line(Heading(2)),
                line(),
                line(Bullet()),
                line(Bullet()),
                line(Bullet(1)),
                line(Numbered()),
                line(Numbered()),
                line(quote = 1),
                line(),
                line(),
                line(),
                line(),
                line(),
                line(Divider),
                line(),
            ),
            rich.lines,
        )
        assertEquals(
            listOf(span(Bold, 22, 28), span(Link("https://x.y/notes"), 34, 43), span(Italic, 82, 86)),
            rich.spans,
        )
    }

    @Test
    fun `styles set by CSS, as an online office suite copies them`() {
        val html =
            """<meta charset="utf-8"><b style="font-weight:normal;" id="docs-internal-guid-1"><p dir="ltr">
            <span style="font-weight:700;">Bold</span><span style="font-weight:400;"> and </span>
            <span style="font-style:italic;">italic</span> <span style="text-decoration:underline;">under</span>
            <span style="text-decoration:line-through;">gone</span> <span style="font-family:'Courier New',monospace;">mono</span>
            </p></b>"""
        val rich = paste(html)
        assertEquals("Bold and italic under gone mono", rich.text)
        assertEquals(
            listOf(
                span(Bold, 0, 4),
                span(Italic, 9, 15),
                span(Underline, 16, 21),
                span(Strikethrough, 22, 26),
                span(Code, 27, 31),
            ),
            rich.spans,
        )
    }

    @Test
    fun `a mail with line breaks, colours and a signature`() {
        val html = """<div dir="ltr">Hi,<br><br><font color="#ff0000">red</font> text<br><div>--&nbsp;<br>Ann</div></div>"""
        val rich = paste(html)
        assertEquals("Hi,\n\nred text\n--\u00A0\nAnn", rich.text)
        assertEquals(emptyList<UiseRichSpan>(), rich.spans)
    }

    @Test
    fun `a word processor's markup, with comments and namespaced tags`() {
        val html =
            """<html xmlns:o="urn:x"><head><style>p { color: red }</style></head><body>
            <!--[if gte mso 9]><xml>x</xml><![endif]--><p class=MsoNormal><b>Bold<o:p></o:p></b></p>
            <script>alert(1)</script><p class=MsoNormal>Next&nbsp;line</p></body></html>"""
        val rich = paste(html)
        assertEquals("Bold\nNext\u00A0line", rich.text)
        assertEquals(listOf(span(Bold, 0, 4)), rich.spans)
    }

    @Test
    fun `links without a scheme or with another one are dropped, mentions are kept`() {
        val html = """<a href="/relative">a</a> <a href="javascript:x()">b</a> <a href="app-mention:u1">@Ann</a> <a href="mailto:a@b.c">m</a>"""
        val rich = paste(html)
        assertEquals("a b @Ann m", rich.text)
        assertEquals(listOf(span(Mention("u1"), 4, 8), span(Link("mailto:a@b.c"), 9, 10)), rich.spans)
    }

    @Test
    fun `entities and images`() {
        val rich = paste("""a &lt;b&gt; &#x1F600; &copy; &unknown; <img src="x.png" alt="a cat"> end""")
        assertEquals("a <b> 😀 © &unknown; a cat end", rich.text)
    }

    @Test
    fun `a list item with a paragraph after a line break goes on in the item`() {
        val rich = paste("<ul><li>a<br>b</li><li>c</li></ul>")
        assertEquals("a\nb\nc", rich.text)
        assertEquals(listOf(line(Bullet()), line(Bullet(), continues = true), line(Bullet())), rich.lines)
    }

    @Test
    fun `the result writes as markdown and loads back`() {
        val rich = paste("<p><b>x</b> <i>y</i></p><ol><li>one</li></ol><pre>a\n  b</pre>")
        val markdown = uiseWriteMarkdown(rich, "app-mention")
        assertEquals("**x** *y*\n\n1. one\n\n```\na\n  b\n```", markdown)
        assertEquals(rich, uiseRichTextFromMarkdown(markdown, "app-mention"))
    }
}
