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

import com.decfile.uise.markdown.UiseMarkdownDocument
import com.decfile.uise.markdown.UiseTextFormat
import com.decfile.uise.markdown.uiseParseMarkdown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.random.Random

private const val SCHEME = "app-mention"

/** Words that are hard to write: markdown syntax, entities, other scripts, emoji. */
private val Words =
    listOf(
        "hello", "world", "a", "x_y", "snake_case", "C#", "2*3", "a~b", "1.", "12)", "#tag", "-", "+", ">", "|", "<b>",
        "&amp;", "&copy;", "a&b", "[x]", "(p)", "!", "\\", "`", "``", "~~", "**", "__", "_", "*", "\"q\"", "'s", "...",
        "=", "===", "---", "e-mail", "a@b.c", "https://e.x/a_b", "www.x.y", ":", "—", "שלום",
        "мир", "😀", "👍🏽", "a\u00A0b", "[ ]", "<https://a>", "![i](u)",
        "foo:", "1.5", "x*", "*x", "_x", "x_", "~x", "x~",
    )
private val Urls =
    listOf("https://example.com", "https://example.com/a_(b)", "mailto:a@b.c", "https://x.y/?a=1&amp;b", "tel:+123", "https://e.x/a_b")

/** A document of random lines. With [aligned], every style starts at the start of a word and ends at the end of one. */
private fun generate(random: Random, aligned: Boolean): UiseRichText {
    val texts = ArrayList<String>()
    val formats = ArrayList<UiseLineFormat>()
    val spans = ArrayList<UiseRichSpan>()
    var offset = 0
    var quote = 0
    var previousListLevel = -1
    val lineCount = random.nextInt(1, 9)
    fun add(text: String, format: UiseLineFormat) {
        texts.add(text)
        formats.add(format)
        offset += text.length + 1
    }
    while (texts.size < lineCount) {
        if (random.nextInt(6) == 0) quote = random.nextInt(0, 3)
        val roll = random.nextInt(100)
        if (roll < 6) {
            // A block of code: its lines are written as they are.
            // The loader writes every block with backticks (desktop ME:1476-1520), so only those come back as they are.
            val fence = "```"
            add(fence + if (random.nextBoolean()) "kotlin" else "", UiseLineFormat(UiseLineKind.Paragraph, quote))
            val code = List(random.nextInt(0, 3)) { List(random.nextInt(0, 4)) { Words.random(random) }.joinToString(" ").trimStart('`', '~') }
            // A block of one empty line is read as an empty block: the parser cannot tell the two apart.
            if (code != listOf("")) code.forEach { add(it, UiseLineFormat(UiseLineKind.Paragraph, quote)) }
            add(fence, UiseLineFormat(UiseLineKind.Paragraph, quote))
            previousListLevel = -1
            continue
        }
        val kind: UiseLineKind
        var continues = false
        when {
            roll < 60 -> kind = UiseLineKind.Paragraph
            roll < 66 -> kind = UiseLineKind.Heading(random.nextInt(1, 4))
            roll < 70 -> kind = UiseLineKind.Divider
            else -> {
                val level = random.nextInt(0, previousListLevel + 2)
                continues = previousListLevel >= 0 && random.nextInt(5) == 0
                kind =
                    when {
                        continues -> UiseLineKind.Bullet(previousListLevel)
                        random.nextBoolean() -> UiseLineKind.Numbered(level, start = random.nextInt(0, 20))
                        else -> UiseLineKind.Bullet(level, checked = if (random.nextInt(4) == 0) random.nextBoolean() else null)
                    }
            }
        }
        val listLevel = listLevel(kind)
        if (listLevel == null) previousListLevel = -1 else if (!continues) previousListLevel = listLevel
        val words = if (kind == UiseLineKind.Divider || random.nextInt(12) == 0) emptyList() else List(random.nextInt(1, 7)) { Words.random(random) }
        val text = words.joinToString(" ")
        // Lines of other quotes, or following a list, change the list context.
        val format = UiseLineFormat(kind, quote, continues)
        if (words.isNotEmpty() && !(text.startsWith("```") || text.startsWith("~~~"))) {
            styles(random, aligned, words, offset).let(spans::addAll)
        } else if (words.isNotEmpty()) {
            // A line that looks like a fence would open a block: keep it a list item or a heading, or make it text.
            if (kind == UiseLineKind.Paragraph) {
                add("x$text", format)
                continue
            }
        }
        add(text, format)
    }
    return UiseRichText(texts.joinToString("\n"), spans, formats)
}

private fun styles(random: Random, aligned: Boolean, words: List<String>, offset: Int): List<UiseRichSpan> {
    val starts = IntArray(words.size)
    for (i in 1 until words.size) starts[i] = starts[i - 1] + words[i - 1].length + 1
    val length = starts.last() + words.last().length
    fun wordRange(): Pair<Int, Int> {
        val a = random.nextInt(words.size)
        val b = random.nextInt(a, minOf(words.size, a + 3))
        return starts[a] to starts[b] + words[b].length
    }
    fun charRange(): Pair<Int, Int> {
        val a = random.nextInt(length)
        val b = random.nextInt(a + 1, length + 1)
        return a to b
    }
    val result = ArrayList<UiseRichSpan>()
    val linked = BooleanArray(length)
    repeat(random.nextInt(0, 5)) {
        val (a, b) = if (aligned) wordRange() else charRange()
        val style =
            when (random.nextInt(8)) {
                0 -> UiseRichStyle.Bold
                1 -> UiseRichStyle.Italic
                2 -> UiseRichStyle.Underline
                3 -> UiseRichStyle.Strikethrough
                4 -> UiseRichStyle.Code
                5 -> UiseRichStyle.Link(Urls.random(random))
                6 -> UiseRichStyle.Mention(if (random.nextBoolean()) "u1" else "user-2")
                else -> UiseRichStyle.Bold
            }
        if (style is UiseRichStyle.Link || style is UiseRichStyle.Mention) {
            if ((a until b).any { linked[it] }) return@repeat
            for (i in a until b) linked[i] = true
            // A mention is a whole: no code inside it.
            if (style is UiseRichStyle.Mention) result.removeAll { it.style == UiseRichStyle.Code && it.start - offset < b && it.end - offset > a }
        }
        if (style == UiseRichStyle.Code && result.any { it.style is UiseRichStyle.Mention && it.start - offset < b && it.end - offset > a }) return@repeat
        result.add(UiseRichSpan(style, offset + a, offset + b))
    }
    // Ranges never cut a pair of surrogates.
    return result.filter { span ->
        val text = words.joinToString(" ")
        fun cuts(i: Int) = i > 0 && i < text.length && text[i].isLowSurrogate()
        !cuts(span.start - offset) && !cuts(span.end - offset)
    }
}

/** The formatting of every character: emphasis bits, code and link, `null` on new lines. */
private class Formatting(val emph: IntArray, val code: BooleanArray, val link: Array<String?>)

private fun formatting(rich: UiseRichText): Formatting {
    val emph = IntArray(rich.text.length)
    val code = BooleanArray(rich.text.length)
    val link = arrayOfNulls<String>(rich.text.length)
    for (span in rich.spans) {
        for (i in span.start until span.end) {
            when (val style = span.style) {
                UiseRichStyle.Code -> code[i] = true
                is UiseRichStyle.Link -> if (link[i] == null) link[i] = style.url
                is UiseRichStyle.Mention -> link[i] = "@" + style.target
                else -> emph[i] = emph[i] or emphasisBit(style)
            }
        }
    }
    return Formatting(emph, code, link)
}

/**
 * Compares the text, the lines and the code and links of [expected] and [actual]. Emphasis is compared on
 * characters that are neither spaces nor code; with [subset], [actual] may have less of it.
 */
private fun assertSame(expected: UiseRichText, actual: UiseRichText, subset: Boolean, context: () -> String) {
    if (expected.text != actual.text || expected.lines != actual.lines) {
        fail("text or lines differ\n${context()}\nexpected: $expected\nactual:   $actual")
    }
    val roles = uiseFenceRoles(expected)
    val a = formatting(expected)
    val b = formatting(actual)
    for (i in expected.text.indices) {
        val c = expected.text[i]
        if (c == '\n' || roles[expected.lineIndex(i)] != UiseFenceRole.None) continue
        if (expected.lines[expected.lineIndex(i)].kind == UiseLineKind.Divider) continue
        if (a.code[i] != b.code[i] || a.link[i] != b.link[i]) {
            fail("code or link differs at $i\n${context()}\nexpected: $expected\nactual:   $actual")
        }
        if (a.code[i] || isSpaceChar(c)) continue
        val ok = if (subset) b.emph[i] and a.emph[i].inv() == 0 else a.emph[i] == b.emph[i]
        if (!ok) fail("emphasis differs at $i ('$c')\n${context()}\nexpected: $expected\nactual:   $actual")
    }
}

/** [rich] without the formatting that the writer leaves out by design: on code blocks, empty lines at the end. */
private fun canonical(rich: UiseRichText): UiseRichText {
    val roles = uiseFenceRoles(rich)
    val spans =
        rich.spans.filter { span -> roles[rich.lineIndex(span.start)] == UiseFenceRole.None }
    var result = UiseRichText(rich.text, spans, rich.lines)
    // Empty lines at the end are not written.
    while (
        result.lines.size > 1 &&
        result.lines.last().kind == UiseLineKind.Paragraph &&
        roles.getOrNull(result.lines.size - 1) == UiseFenceRole.None &&
        result.lineStart(result.lines.size - 1) == result.text.length
    ) {
        result = UiseRichText(result.text.dropLast(1), result.spans, result.lines.dropLast(1))
    }
    // An empty text is nothing to quote.
    if (result.text.isEmpty()) result = UiseRichText("")
    return result
}

class UiseMarkdownRoundTripTest {
    @Test
    fun `styles from word to word come back exactly`() {
        var dropped = 0
        for (seed in 0 until 2000) {
            val rich = canonical(generate(Random(seed), aligned = true))
            val writer = UiseMarkdownWriter(SCHEME)
            val markdown = writer.write(rich, fences = true)
            dropped += writer.dropped
            val loaded = uiseRichTextFromMarkdown(markdown, SCHEME)
            assertSame(rich, loaded, subset = false) { "seed $seed\nmarkdown:\n$markdown" }
        }
        assertEquals(0, dropped)
    }

    @Test
    fun `any styles keep the text, the lines, the code and the links, and a loaded text is written the same again`() {
        var dropped = 0
        for (seed in 0 until 2000) {
            val rich = canonical(generate(Random(10_000 + seed), aligned = false))
            val writer = UiseMarkdownWriter(SCHEME)
            val markdown = writer.write(rich, fences = true)
            dropped += writer.dropped
            val loaded = uiseRichTextFromMarkdown(markdown, SCHEME)
            assertSame(rich, loaded, subset = true) { "seed ${10_000 + seed}\nmarkdown:\n$markdown" }
            // Saved again without a change, a message is written as it was. (The first writing may still differ in what
            // does not show: emphasis on the spaces and code of the model.)
            val again = uiseWriteMarkdown(loaded, SCHEME)
            assertEquals("seed ${10_000 + seed}", again, uiseWriteMarkdown(uiseRichTextFromMarkdown(again, SCHEME), SCHEME))
        }
        // Mostly an underline that starts or ends inside a word.
        println("Runs of a style left out in 2000 documents: $dropped")
    }

    @Test
    fun `a message renders the same before and after it is edited`() {
        for (markdown in Corpus) {
            val loaded = uiseRichTextFromMarkdown(markdown, SCHEME)
            val written = uiseWriteMarkdown(loaded, SCHEME)
            assertEquals(markdown, loaded, uiseRichTextFromMarkdown(written, SCHEME))
            assertEquals(markdown, written, uiseWriteMarkdown(uiseRichTextFromMarkdown(written, SCHEME), SCHEME))
            if (markdown in Unchanged) {
                assertEquals(markdown, render(markdown), render(written))
            }
        }
    }

    private fun render(markdown: String): UiseMarkdownDocument = uiseParseMarkdown(markdown, UiseTextFormat.Markdown)

    @Test
    fun `writing and loading a message at the size limit is fast`() {
        val random = Random(7)
        val lines = ArrayList<String>()
        val spans = ArrayList<UiseRichSpan>()
        var offset = 0
        while (offset < 65_536 - 80) {
            val words = List(10) { Words.random(random) }
            styles(random, aligned = true, words, offset).let(spans::addAll)
            val text = words.joinToString(" ")
            lines.add(text)
            offset += text.length + 1
        }
        val rich = UiseRichText(lines.joinToString("\n"), spans)
        repeat(3) { uiseRichTextFromMarkdown(uiseWriteMarkdown(rich, SCHEME), SCHEME) }
        val started = System.nanoTime()
        val markdown = uiseWriteMarkdown(rich, SCHEME)
        val written = System.nanoTime()
        uiseRichTextFromMarkdown(markdown, SCHEME)
        val loaded = System.nanoTime()
        val writeMs = (written - started) / 1_000_000
        val loadMs = (loaded - written) / 1_000_000
        println("${rich.text.length} characters, ${lines.size} lines: written in $writeMs ms, loaded in $loadMs ms")
        assertTrue("written in $writeMs ms, loaded in $loadMs ms", writeMs + loadMs < 1000)
    }

    private companion object {
        /** Messages as people write them; those in [Unchanged] are drawn the same after the editor wrote them. */
        val Unchanged =
            listOf(
                "Hello **world**, see [the notes](https://x.y/n).",
                "Line one\nLine two\n\u200B\nafter a blank line",
                "# Title\n\nSome *text* with `code` and ~~gone~~ _underlined_.",
                "- one\n- two\n  - nested\n- [x] done\n- [ ] todo",
                "3. three\n4. four\n   1. sub",
                "> quoted\n> > deeper\n\nnot quoted",
                "```kotlin\nval a = \"*x*\"\n```",
                "Hi [@Ann](app-mention:u1)!",
                "- - -",
                "a\n\n- - -\n\nb",
                "**bold _and underlined_**",
                "Escaped \\*stars\\* and a\\_b and 1\\. x",
            )

        val Corpus =
            Unchanged +
                listOf(
                    "Setext\n===",
                    "Lazy\ncontinuation\n\n* star bullets\n+ plus bullets",
                    "| a | b |\n|---|:-:|\n| 1 | **2** |",
                    "Text <b>with html</b> &amp; entities &copy;",
                    "![image](https://i.x/a.png) and https://auto.link",
                    "1) paren\n2) list",
                    "    indented code",
                    "~~~\ntilde fence\n~~~",
                    "- a\n\n  paragraph in item\n\n  > quote in item",
                    "> - list in quote\n>   continued",
                    "***bold italic*** and *__mixed__*",
                    "Trailing spaces  \nhard break",
                    "[ref link][r]\n\n[r]: https://r.x",
                )
    }
}
