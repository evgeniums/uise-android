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

private const val SIZE = 65_536

/** Generous, so that a slow machine passes; a text that takes quadratic time needs far longer. */
private const val LIMIT_MS = 2_000L

/** [unit] repeated to the largest size that is parsed. */
private fun filled(unit: String) = unit.repeat(SIZE / unit.length + 1).take(SIZE)

class UiseMarkdownHostileTest {
    private val inputs =
        mapOf(
            "quotes" to filled("> "),
            "quote lines" to filled("> > > > > > > > x\n"),
            "nested lists" to filled("- "),
            "indented lists" to (0 until 400).joinToString("\n") { "  ".repeat(it) + "- x" },
            "brackets" to filled("["),
            "images" to filled("!["),
            "links" to filled("[a]("),
            "nested brackets" to "[".repeat(SIZE / 2) + "]".repeat(SIZE / 2),
            "asterisks" to filled("*a **a "),
            "underscores" to filled("_a "),
            "emphasis" to "a**b" + filled("c* "),
            "tildes" to filled("~~a "),
            "comments" to filled("x <!--"),
            "angles" to filled("<"),
            "backticks" to (1..360).joinToString("x") { "`".repeat(it) },
            "short lines" to filled("a\n"),
            "openers" to "a\n" + filled("-\n#\n>"),
            "long line" to filled("a"),
            "long word of dots" to filled("a."),
            "at signs" to filled("a@"),
            "schemes" to filled("a://"),
            "hosts" to filled("www."),
            "urls" to filled("https://a.example/_ "),
            "entities" to filled("&amp"),
            "backslashes" to filled("\\"),
            "table" to "|a".repeat(200) + "|\n" + "|-".repeat(200) + "|\n" + filled("|x\n"),
            "pipes" to filled("|"),
        )

    @Test
    fun noInputTakesLong() {
        // The first call loads the classes.
        for (format in UiseTextFormat.entries) uiseParseMarkdown("**a** https://a.example |b|", format)
        val slow = mutableListOf<String>()
        for ((name, text) in inputs) {
            for (format in UiseTextFormat.entries) {
                val started = System.nanoTime()
                uiseParseMarkdown(text, format)
                val millis = (System.nanoTime() - started) / 1_000_000
                if (millis > LIMIT_MS) slow += "$name ($format): $millis ms"
            }
        }
        assertTrue(slow.toString(), slow.isEmpty())
    }

    @Test
    fun aTableThatIsTooLargeIsShownAsText() {
        val table = "|a|b|\n|-|-|\n" + "|1|2|\n".repeat(5_000)
        val block = uiseParseMarkdown(table).blocks.single() as UiseMarkdownBlock.Paragraph
        assertEquals(table, block.content.text)
    }

    @Test
    fun aTableWithinTheLimitIsATable() {
        val table = "|a|b|\n|-|-|\n" + "|1|2|\n".repeat(400)
        assertEquals(400, (uiseParseMarkdown(table).blocks.single() as UiseMarkdownBlock.Table).rows.size)
    }
}
