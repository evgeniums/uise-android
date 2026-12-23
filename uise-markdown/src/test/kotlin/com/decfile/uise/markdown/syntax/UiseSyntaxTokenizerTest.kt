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

package com.decfile.uise.markdown.syntax

import com.decfile.uise.markdown.syntax.UiseSyntaxKind.Callable
import com.decfile.uise.markdown.syntax.UiseSyntaxKind.Comment
import com.decfile.uise.markdown.syntax.UiseSyntaxKind.Keyword
import com.decfile.uise.markdown.syntax.UiseSyntaxKind.Literal
import com.decfile.uise.markdown.syntax.UiseSyntaxKind.Type
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** The cases of the desktop's highlighter, so that both colour code the same way. */
class UiseSyntaxTokenizerTest {
    private var open: SyntaxOpen? = null

    /** The runs of [line] as text and kind; [open] is what the line leaves open. */
    private fun scan(tag: String, line: String, before: SyntaxOpen? = null): List<Pair<String, UiseSyntaxKind>> {
        val found = mutableListOf<Pair<String, UiseSyntaxKind>>()
        var last = 0
        open =
            tokenizeSyntaxLine(SyntaxLanguages.find(tag)!!, line, before) {
                assertTrue("$line: $it", it.start >= last && it.end > it.start && it.end <= line.length)
                last = it.end
                found += line.substring(it.start, it.end) to it.kind
            }
        return found
    }

    @Test
    fun plainLinesHaveNoRuns() {
        for (line in listOf("", "     ", "(); {} [] =", "foo", "a1", "interface", "_int", "int_t")) {
            assertEquals(line, emptyList<Any>(), scan("cpp", line))
        }
    }

    @Test
    fun wordsGetTheirKind() {
        assertEquals(listOf("if" to Keyword), scan("cpp", "if ("))
        assertEquals(listOf("int" to Type), scan("cpp", "int"))
        assertEquals(listOf("true" to Literal), scan("cpp", "true"))
        assertEquals(listOf("printf" to Callable), scan("cpp", "printf"))
        assertEquals(listOf("foo" to Callable), scan("cpp", "foo ("))
        assertTrue("include" to Keyword in scan("cpp", "#include <stdio.h>"))
        for (word in listOf("select", "SELECT", "SeLeCt")) assertEquals(listOf(word to Keyword), scan("sql", word))
    }

    @Test
    fun numbers() {
        for (number in listOf("0x1F", "1e-9", "1_000", "3.14f", "2E+5")) {
            assertEquals(listOf(number to Literal), scan("rust", number))
        }
    }

    @Test
    fun stringsAndCommentsDoNotMix() {
        assertEquals(listOf("\"# not a comment\"" to Literal), scan("python", "x = \"# not a comment\""))
        assertTrue(scan("cpp", "auto s = \"http://example.com\";").none { it.second == Comment })
        assertEquals(listOf("/* if this were code */" to Comment), scan("cpp", "/* if this were code */"))
        assertEquals(listOf("\"a\\\"b\"" to Literal), scan("cpp", "\"a\\\"b\""))
    }

    @Test
    fun anOpenStringEndsWithItsLine() {
        assertEquals(listOf("\"abc" to Literal), scan("cpp", "\"abc"))
        assertNull(open)
        // The line ends in the middle of an escape.
        assertEquals(listOf("\"abc\\" to Literal), scan("cpp", "\"abc\\"))
    }

    @Test
    fun aBlockCommentGoesOnOverLines() {
        scan("cpp", "/* start")
        assertEquals(listOf("middle" to Comment), scan("cpp", "middle", open))
        assertEquals(listOf("end */" to Comment, "code" to Callable), scan("cpp", "end */ code();", open))
        assertNull(open)
    }

    @Test
    fun commentsNestInRust() {
        val line = "/* outer /* inner */ still outer"
        assertEquals(listOf(line to Comment), scan("rust", line))
        assertNotNull(open)
        assertEquals("*/" to Comment, scan("rust", "*/ code();", open).first())
        assertNull(open)
    }

    @Test
    fun aLuaBlockCommentIsNotALineComment() {
        scan("lua", "--[[ start")
        assertEquals(listOf("end ]]" to Comment, "f" to Callable), scan("lua", "end ]] f()", open))
        assertEquals(listOf("-- note" to Comment), scan("lua", "-- note"))
    }

    @Test
    fun tripleQuotesGoOnOverLines() {
        scan("python", "\"\"\"start")
        assertEquals(listOf("middle" to Literal), scan("python", "middle", open))
        assertEquals(listOf("end\"\"\"" to Literal), scan("python", "end\"\"\"", open))
        assertNull(open)
        assertEquals(1, scan("python", "'''triple' still open").size)
        assertNotNull(open)
    }

    @Test
    fun whatAnotherLanguageLeftOpenIsForgotten() {
        scan("cpp", "/* unterminated")
        assertEquals("def" to Keyword, scan("python", "def f():", open).first())
    }

    @Test
    fun languagesWithLinesOfTheirOwn() {
        assertEquals("name" to Keyword, scan("yaml", "  name: value").first())
        assertEquals(listOf("[section]" to Type), scan("ini", "[section]"))
        assertEquals("key" to Keyword, scan("ini", "key = 1").first())
        assertEquals("all" to Callable, scan("make", "all: build").first())
        assertEquals("start" to Callable, scan("asm", "start: mov").first())
        assertEquals(listOf("a" to Keyword, "href" to Callable, "\"x\"" to Literal, "a" to Keyword), scan("html", "<a href=\"x\">t</a>"))
        assertEquals("card" to Type, scan("css", ".card {").first())
        assertEquals("background-color" to Keyword, scan("css", "background-color: red").first())
    }

    @Test
    fun tagsFindTheirLanguage() {
        for (tag in listOf("C++", "cxx", "  CPP  ", ".cpp", "h")) assertEquals("cpp", SyntaxLanguages.find(tag)?.id)
        assertSame(SyntaxLanguages.generic, SyntaxLanguages.find("unknown"))
        assertNull(SyntaxLanguages.find(null))
        assertNull(SyntaxLanguages.find("  "))
        assertEquals(listOf("42" to Literal), scan("unknown", "fun x = 42"))
    }

    @Test
    fun otherScripts() {
        assertEquals(listOf("code" to Callable), scan("cpp", "\u043f\u0440\u0438\u0432\u0435\u0442 \uD83D\uDE00 code();"))
    }

    @Test
    fun highlightingKeepsTheText() {
        val code = "/* a\n b */ int x = 1;\r\n\nreturn x;\n"
        val shown = uiseHighlightCode(code, "cpp", UiseSyntaxColors.Light)
        assertEquals(code, shown.text)
        assertEquals(
            listOf("/* a", " b */", "int", "1", "return"),
            shown.spanStyles.map { code.substring(it.start, it.end) },
        )
        assertTrue(uiseHighlightCode(code, null, UiseSyntaxColors.Light).spanStyles.isEmpty())
    }
}
