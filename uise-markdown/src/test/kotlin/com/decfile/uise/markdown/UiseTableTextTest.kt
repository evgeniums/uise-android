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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UiseTableTextTest {
    private fun table(vararg cells: String): UiseMarkdownBlock.Table {
        val source = "| ${cells.joinToString(" | ")} |\n|${"---|".repeat(cells.size)}\n| ${cells.joinToString(" | ")} |"
        return uiseParseMarkdown(source).blocks.single() as UiseMarkdownBlock.Table
    }

    @Test
    fun markdownReadsBackAsTheSameTable() {
        val tables =
            listOf(
                table("a", "**bold**", "*italic*", "_under_", "~~gone~~", "`code`"),
                table("**bold and *both* here**", "*x **y***", "**a**b"),
                table("[a link](https://example.com/a_b)", "https://example.com/x_y", "**[bold](https://example.org)**"),
                table("a \\| b", "`a \\| b`", "2 \\* 3 \\* 4", "\\`tick\\`", "snake\\_case\\_name", "\\[x\\]"),
                table("a \\<b\\> &amp; c", "", "\\~\\~no\\~\\~", "back\\\\slash"),
                table("`` a`b ``", "www.example.com", "me@example.com"),
            )
        for (table in tables) {
            val written = table.toMarkdown()
            assertEquals(written, table, uiseParseMarkdown(written).blocks.single())
        }
    }

    @Test
    fun htmlEscapesTheText() {
        val html = table("a \\<b\\> &amp; \"c\"", "[x](https://example.com/?a=1&b=2)", "**`v`**").toHtml()
        assertTrue(html, html.contains("<td>a &lt;b&gt; &amp; &quot;c&quot;</td>"))
        assertTrue(html, html.contains("<a href=\"https://example.com/?a=1&amp;b=2\">x</a>"))
        assertTrue(html, html.contains("<b><code>v</code></b>"))
    }

    @Test
    fun tabsAndLineEndsInACellDoNotBreakTheRows() {
        val cell = UiseInlineText("a\tb\nc")
        val table = UiseMarkdownBlock.Table(listOf(cell, UiseInlineText("d")), emptyList())
        assertEquals("a b c\td", table.toTabSeparated())
        assertTrue(table.toMarkdown().startsWith("| a b c | d |") || table.toMarkdown().startsWith("| a\tb c | d |"))
    }
}
