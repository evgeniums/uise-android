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

import com.decfile.uise.markdown.UiseInlineStyle.Bold
import com.decfile.uise.markdown.UiseInlineStyle.Code
import com.decfile.uise.markdown.UiseInlineStyle.Italic
import com.decfile.uise.markdown.UiseInlineStyle.Strikethrough
import com.decfile.uise.markdown.UiseInlineStyle.Underline
import com.decfile.uise.markdown.UiseMarkdownBlock.Divider
import com.decfile.uise.markdown.UiseMarkdownBlock.Heading
import com.decfile.uise.markdown.UiseMarkdownBlock.ListBlock
import com.decfile.uise.markdown.UiseMarkdownBlock.Paragraph
import com.decfile.uise.markdown.UiseMarkdownBlock.Quote
import com.decfile.uise.markdown.UiseMarkdownBlock.Table
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.decfile.uise.markdown.UiseMarkdownBlock.Code as CodeBlock

private fun parse(text: String, options: UiseMarkdownOptions = UiseMarkdownOptions()) =
    uiseParseMarkdown(text, UiseTextFormat.Markdown, options)

private fun blocks(text: String, options: UiseMarkdownOptions = UiseMarkdownOptions()) = parse(text, options).blocks

/** The content of a text that is one paragraph. */
private fun inline(text: String, options: UiseMarkdownOptions = UiseMarkdownOptions()): UiseInlineText =
    (blocks(text, options).single() as Paragraph).content

private fun paragraph(text: String) = Paragraph(UiseInlineText(text))

private fun UiseInlineText.styled() = styles.map { text.substring(it.start, it.end) to it.style }

private fun UiseInlineText.linked() = links.map { text.substring(it.start, it.end) to it.url }

private fun items(block: UiseMarkdownBlock) = (block as ListBlock).items

/** The deepest nesting of lists and quotes. */
private fun depth(blocks: List<UiseMarkdownBlock>): Int =
    blocks.maxOfOrNull { block ->
        when (block) {
            is Quote -> 1 + depth(block.blocks)
            is ListBlock -> 1 + block.items.maxOf { depth(it.blocks) }
            else -> 0
        }
    } ?: 0

class UiseMarkdownParserTest {
    @Test
    fun emptyTextHasNoBlocks() {
        assertEquals(emptyList<UiseMarkdownBlock>(), blocks(""))
        assertEquals(emptyList<UiseMarkdownBlock>(), uiseParseMarkdown("", UiseTextFormat.Plain).blocks)
    }

    @Test
    fun specialCharactersAreText() {
        assertEquals("5 < 10 & \"quoted\"", inline("5 < 10 & \"quoted\"").text)
        assertEquals("a & b \u00A9 *", inline("a &amp; b &copy; \\*").text)
    }

    @Test
    fun everyNewLineIsALineBreakOfOneParagraph() {
        assertEquals("line one\nline two", inline("line one\nline two").text)
        assertEquals("aa\nbb\ncc", inline("aa  \nbb\\\ncc").text)
    }

    @Test
    fun aBlankLineSeparatesParagraphs() {
        assertEquals(listOf(paragraph("aa"), paragraph("bb")), blocks("aa\n\n\n\nbb"))
    }

    @Test
    fun aBlankLineMarkerStaysAParagraph() {
        assertEquals(
            listOf(paragraph("Hello"), paragraph("\u200B"), paragraph("World")),
            blocks("Hello\n\n\u200B\n\nWorld"),
        )
    }

    @Test
    fun headingsHaveTheirLevel() {
        for (level in 1..6) {
            val heading = blocks("#".repeat(level) + " Heading").single() as Heading
            assertEquals(level, heading.level)
            assertEquals("Heading", heading.content.text)
        }
    }

    @Test
    fun textUnderAHeadingIsNotPartOfIt() {
        assertEquals(
            listOf(Heading(1, UiseInlineText("Title")), paragraph("body text")),
            blocks("# Title\nbody text\n"),
        )
    }

    @Test
    fun emphasis() {
        val content = inline("**bold** *italic* ~~strike~~ ~one~")
        assertEquals("bold italic strike one", content.text)
        assertEquals(
            listOf("bold" to Bold, "italic" to Italic, "strike" to Strikethrough, "one" to Strikethrough),
            content.styled(),
        )
    }

    @Test
    fun underscoresUnderline() {
        val content = inline("_one_ __two__ *three* **four** snake_case_name")
        assertEquals("one two three four snake_case_name", content.text)
        assertEquals(
            listOf("one" to Underline, "two" to Underline, "three" to Italic, "four" to Bold),
            content.styled(),
        )
    }

    @Test
    fun nestedEmphasis() {
        val content = inline("***~~_all_~~***")
        assertEquals("all", content.text)
        assertEquals(setOf(Bold, Italic, Strikethrough, Underline), content.styles.map { it.style }.toSet())
    }

    @Test
    fun inlineCodeIsTakenAsItIs() {
        val content = inline("`if (a < b && c) **x**`")
        assertEquals("if (a < b && c) **x**", content.text)
        assertEquals(listOf(content.text to Code), content.styled())
    }

    @Test
    fun fencedCodeKeepsItsLinesAndLanguage() {
        assertEquals(listOf(CodeBlock("int a;\n\n  int b;")), blocks("```\nint a;\n\n  int b;\n```"))
        assertEquals(listOf(CodeBlock("int a=1;", "cpp")), blocks("```cpp title\nint a=1;\n```"))
    }

    @Test
    fun aFenceNeedsNoBlankLineAroundIt() {
        assertEquals(
            listOf(paragraph("before"), CodeBlock("code"), paragraph("after")),
            blocks("before\n```\ncode\n```\nafter\n"),
        )
    }

    @Test
    fun indentedCode() {
        assertEquals(
            listOf(paragraph("Paragraph."), CodeBlock("indented code\nsecond line")),
            blocks("Paragraph.\n\n    indented code\n    second line\n"),
        )
    }

    @Test
    fun htmlIsText() {
        assertEquals(listOf(CodeBlock("<script>alert(1)</script>")), blocks("```\n<script>alert(1)</script>\n```"))
        assertEquals("hello <script>alert(1)</script> world", inline("hello <script>alert(1)</script> world").text)
        assertEquals("<div>\n**x**", inline("<div>\n**x**").text.replace("x", "**x**"))
        assertEquals("List<String> names", inline("List<String> names").text)
    }

    @Test
    fun bulletList() {
        val list = blocks("- one\n- two\n- three").single() as ListBlock
        assertEquals(false, list.ordered)
        assertEquals(listOf("one", "two", "three"), list.items.map { (it.blocks.single() as Paragraph).content.text })
        assertEquals(listOf(null, null, null), list.items.map { it.checked })
    }

    @Test
    fun orderedListKeepsItsStart() {
        assertEquals(true, (blocks("1. one\n2. two").single() as ListBlock).ordered)
        assertEquals(3, (blocks("3. one\n4. two").single() as ListBlock).start)
        assertEquals(0, (blocks("0. one").single() as ListBlock).start)
    }

    @Test
    fun aListNeedsNoBlankLineBeforeIt() {
        val found = blocks("intro line\n- alpha\n- beta\n")
        assertEquals(paragraph("intro line"), found[0])
        assertEquals(2, items(found[1]).size)
    }

    @Test
    fun aListItemContinuesOnTheNextLine() {
        val list = blocks("- alpha\n  continued\n").single()
        assertEquals("alpha\ncontinued", (items(list).single().blocks.single() as Paragraph).content.text)
    }

    @Test
    fun threeListLevels() {
        val found = blocks("- one\n- two\n  - inner\n  - inner2\n    - deep\n    - deep2\n")
        assertEquals(3, depth(found))
        assertEquals(2, items(found.single()).size)
    }

    @Test
    fun taskList() {
        val found = blocks("- [ ] todo\n- [x] done").single()
        assertEquals(listOf(false, true), items(found).map { it.checked })
        assertEquals(listOf(paragraph("todo")), items(found)[0].blocks)
    }

    @Test
    fun escapedTaskBoxIsText() {
        val found = blocks("- \\[x\\] text\n- &#91; ] entity\n> 1. [X]\ttab").map { if (it is Quote) it.blocks.single() else it }
        assertEquals(listOf(null, null), items(found[0]).map { it.checked })
        assertEquals(listOf(paragraph("[x] text")), items(found[0])[0].blocks)
        assertEquals(listOf(paragraph("[ ] entity")), items(found[0])[1].blocks)
        assertEquals(listOf(true), items(found[1]).map { it.checked })
        assertEquals(listOf(paragraph("tab")), items(found[1])[0].blocks)
    }

    @Test
    fun nestedQuote() {
        val outer = blocks("> level one\n> > level two").single() as Quote
        assertEquals(paragraph("level one"), outer.blocks[0])
        assertEquals(Quote(listOf(paragraph("level two"))), outer.blocks[1])
    }

    @Test
    fun thematicBreak() {
        assertEquals(listOf(paragraph("above"), Divider, paragraph("below")), blocks("above\n\n---\n\nbelow"))
    }

    @Test
    fun tableWithHeaderAndRows() {
        val table = blocks("| A | B |\n|---|---|\n| 1 | **2** |\n| 3 |").single() as Table
        assertEquals(listOf("A", "B"), table.header.map { it.text })
        assertEquals(listOf(listOf("1", "2"), listOf("3", "")), table.rows.map { row -> row.map { it.text } })
        assertEquals(listOf("2" to Bold), table.rows[0][1].styled())
    }

    @Test
    fun explicitLinkIsOneLink() {
        assertEquals(listOf("Example" to "https://example.com"), inline("[Example](https://example.com)").linked())
        val urlAsTitle = inline("[https://a.example](https://b.example)")
        assertEquals(listOf("https://a.example" to "https://b.example"), urlAsTitle.linked())
    }

    @Test
    fun aLongTypedUrlIsShownElidedAndStillLeadsToTheWholeOfIt() {
        val url = "https://example.com/" + "x".repeat(100)
        val content = inline("see $url now")
        val (shown, target) = content.linked().single()
        assertEquals(64, shown.length)
        assertEquals(url.take(31), shown.take(31))
        assertEquals('\u2026', shown[31])
        assertEquals(url.takeLast(32), shown.takeLast(32))
        assertEquals(url, target)
        assertEquals("see $shown now", content.text)
    }

    @Test
    fun aLinkWrittenWithATitleIsNotElided() {
        val url = "https://example.com/" + "x".repeat(100)
        assertEquals(listOf(url to url), inline("[$url]($url)").linked())
    }

    @Test
    fun typedUrlsAndAddressesAreLinks() {
        assertEquals(
            listOf("https://example.com" to "https://example.com", "www.example.org" to "https://www.example.org"),
            inline("visit https://example.com or www.example.org.").linked(),
        )
        assertEquals(listOf("me@example.com" to "mailto:me@example.com"), inline("contact me@example.com").linked())
    }

    @Test
    fun aUrlWithUnderscoresIsOneLink() {
        val url = "https://example.com/a_b_c?d=_e"
        assertEquals(listOf(url to url), inline("see $url now").linked())
    }

    @Test
    fun otherSchemesStayText() {
        for (text in listOf("[bad](javascript:alert(1))", "[bad](file:///etc)", "[bad](/relative)", "[bad](#top)")) {
            val content = inline(text)
            assertEquals("bad", content.text)
            assertEquals(emptyList<UiseTextLink>(), content.links)
        }
        assertEquals(emptyList<UiseTextLink>(), inline("[a](<https://exa mple.com>)").links)
        assertEquals(emptyList<UiseTextLink>(), inline("open intent://x").links)
    }

    @Test
    fun aSchemeOfTheAppIsAllowedWhenAdded() {
        val text = "[User](app-mention:srv1/0123-ab_cd)"
        assertEquals(emptyList<UiseTextLink>(), inline(text).links)
        val options = UiseMarkdownOptions(allowedLinkSchemes = UiseDefaultLinkSchemes + "app-mention")
        assertEquals(listOf("User" to "app-mention:srv1/0123-ab_cd"), inline(text, options).linked())
    }

    @Test
    fun linksBeyondTheLimitStayText() {
        val text = (0 until 5).joinToString(" ") { "https://example.com/$it" }
        val content = inline(text, UiseMarkdownOptions(maxLinks = 2))
        assertEquals(2, content.links.size)
        assertEquals(text, content.text)
    }

    @Test
    fun codeIsNeverLinked() {
        assertEquals(emptyList<UiseTextLink>(), inline("`https://example.com` printed").links)
        assertEquals(listOf(CodeBlock("https://example.com")), blocks("```\nhttps://example.com\n```"))
    }

    @Test
    fun theFinderSeesPlainTextOnly() {
        val seen = mutableListOf<String>()
        val options =
            UiseMarkdownOptions(findLinks = {
                seen += it
                emptyList()
            })
        parse("[a link](https://example.com) and `inline code` and plain_text", options)
        assertEquals(listOf(" and ", " and plain_text"), seen)
    }

    @Test
    fun theFinderOfAnAppAddsLinks() {
        val options =
            UiseMarkdownOptions(
                allowedLinkSchemes = UiseDefaultLinkSchemes + "app-mention",
                findLinks = { text ->
                    val at = text.indexOf("@alice")
                    val found = if (at < 0) emptyList() else listOf(UiseTextLink(at, at + 6, "app-mention:1"))
                    uiseFindLinks(text) + found
                },
            )
        assertEquals(
            listOf("@alice" to "app-mention:1", "https://a.example" to "https://a.example"),
            inline("hi @alice, see https://a.example", options).linked(),
        )
    }

    @Test
    fun brokenRangesOfAFinderAreIgnored() {
        val options =
            UiseMarkdownOptions(findLinks = {
                listOf(
                    UiseTextLink(-1, 2, "https://a.example"),
                    UiseTextLink(2, 99, "https://a.example"),
                    UiseTextLink(3, 3, "https://a.example"),
                    UiseTextLink(0, 4, "https://first.example"),
                    UiseTextLink(2, 6, "https://overlap.example"),
                )
            })
        assertEquals(listOf("some" to "https://first.example"), inline("some text", options).linked())
        assertEquals("some text", inline("some text", options).text)
    }

    @Test
    fun imagesShowTheirDescription() {
        val content = inline("![alt text](https://example.com/pic.png)")
        assertEquals(listOf("alt text" to "https://example.com/pic.png"), content.linked())
        assertEquals("alt text", inline("![alt text](data:image/png;base64,AA)").text)
        assertEquals(emptyList<UiseTextLink>(), inline("![alt text](data:image/png;base64,AA)").links)
        assertEquals("https://example.com/p.png", inline("![](https://example.com/p.png)").text)
        val inLink = inline("[![alt](https://a.example/p.png)](https://b.example)")
        assertEquals(listOf("alt" to "https://b.example"), inLink.linked())
    }

    @Test
    fun plainTextOfAPreview() {
        assertEquals("bold and italic and code", parse("**bold** and *italic* and `code`").plainText())
        assertEquals(
            "Title\none\ntwo\nquoted\nA B\n1 2\ncode",
            parse("# Title\n- one\n- two\n\n> quoted\n\n|A|B|\n|-|-|\n|1|2|\n\n```\ncode\n```").plainText(),
        )
    }

    @Test
    fun aPlainTextIsNotChanged() {
        val text = "  **not bold** _nor_ `this`\n\n\n# nor a heading <b>  "
        assertEquals(paragraph(text), uiseParseMarkdown(text, UiseTextFormat.Plain).blocks.single())
    }

    @Test
    fun aLongUrlOfAPlainTextIsShortened() {
        val url = "https://example.com/" + "a".repeat(100) + "end"
        val content = (uiseParseMarkdown("go $url", UiseTextFormat.Plain).blocks.single() as Paragraph).content
        val (shown, target) = content.linked().single()
        assertEquals(64, shown.length)
        assertTrue(shown.startsWith("https://example.com/") && shown.endsWith("end") && '\u2026' in shown)
        assertEquals(url, target)
        assertEquals("go $shown", content.text)
        // A markdown text shortens it the same way (a link written with a title is kept as written).
        assertEquals(shown, inline(url).text)
    }

    @Test
    fun shorteningDoesNotSplitAnEmoji() {
        val url = "https://example.com/" + "\uD83D\uDE00".repeat(60)
        val options = UiseMarkdownOptions(findLinks = { listOf(UiseTextLink(0, it.length, url)) })
        for (shift in 0..1) {
            val shown = (uiseParseMarkdown("x".repeat(shift) + url, UiseTextFormat.Plain, options).blocks.single()
                as Paragraph).content.text
            assertTrue(shown.codePoints().noneMatch { it in 0xD800..0xDFFF })
        }
    }

    @Test
    fun aMarkdownTextIsCutAtTheLimit() {
        val options = UiseMarkdownOptions(maxSourceChars = 3)
        assertEquals("abc", inline("abcdef", options).text)
        assertEquals("ab", inline("ab\uD83D\uDE00", options).text)
    }

    @Test
    fun aLongPlainTextKeepsEverythingButTheLinks() {
        val text = "https://a.example and more"
        val content = (uiseParseMarkdown(text, UiseTextFormat.Plain, UiseMarkdownOptions(maxSourceChars = 5))
            .blocks.single() as Paragraph).content
        assertEquals(UiseInlineText(text), content)
    }

    @Test
    fun deepNestingIsFlattened() {
        for (text in listOf("> ".repeat(20) + "deep", (0 until 20).joinToString("\n") { "  ".repeat(it) + "- x" })) {
            assertEquals(MAX_BLOCK_DEPTH, depth(blocks(text)))
        }
        assertTrue(parse("> ".repeat(20) + "deep").plainText().contains("deep"))
    }

    @Test
    fun tooManyBlocksAreShownAsText() {
        val text = "- x\n".repeat(MAX_BLOCKS)
        assertEquals(listOf(paragraph(text)), blocks(text))
        assertEquals(1, blocks("- x\n".repeat(100)).size)
        assertEquals(100, items(blocks("- x\n".repeat(100)).single()).size)
    }

    @Test
    fun aTextThatWouldVanishIsShownAsIt() {
        val text = "[1]: https://example.com"
        assertEquals(listOf(paragraph(text)), blocks(text))
    }
}
