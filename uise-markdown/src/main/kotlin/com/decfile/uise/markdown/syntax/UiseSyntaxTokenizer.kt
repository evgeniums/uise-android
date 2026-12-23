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

/** A run of [kind] over the characters of a line from [start] up to, not including, [end]. */
internal data class SyntaxSpan(val start: Int, val end: Int, val kind: UiseSyntaxKind)

/** A comment or string that the end of a line left open: the next line starts in it. */
internal data class SyntaxOpen(
    val language: SyntaxLanguage,
    /** The quote of a triple-quoted string; `null` for a block comment. */
    val quote: Char? = null,
    /** How many comments are open in each other. */
    val depth: Int = 0,
)

/**
 * Scans one line of code from left to right and gives its runs to [emit], in order and without overlaps. [open] is
 * what the line before left open; the result is what this one leaves open.
 *
 * At every position the first of these that matches wins: comment, string, tag, number, word. So a `#` in a string is
 * no comment, and a keyword in a comment no keyword.
 */
internal fun tokenizeSyntaxLine(
    language: SyntaxLanguage,
    line: String,
    open: SyntaxOpen?,
    emit: (SyntaxSpan) -> Unit,
): SyntaxOpen? = SyntaxLineScan(language, line, emit).run(open?.takeIf { it.language === language })

private class SyntaxLineScan(
    private val language: SyntaxLanguage,
    private val line: String,
    private val emit: (SyntaxSpan) -> Unit,
) {
    private val length = line.length
    private var inTag = false

    private fun emit(start: Int, end: Int, kind: UiseSyntaxKind) {
        if (end > start) emit(SyntaxSpan(start, end, kind))
    }

    fun run(open: SyntaxOpen?): SyntaxOpen? {
        var at: Int
        if (open == null) {
            at = lineStart()
        } else if (open.quote == null) {
            val (end, depth) = commentEnd(0, open.depth)
            emit(0, if (end < 0) length else end, UiseSyntaxKind.Comment)
            if (end < 0) return open.copy(depth = depth)
            at = end
        } else {
            val end = tripleQuoteEnd(0, open.quote)
            emit(0, if (end < 0) length else end, UiseSyntaxKind.Literal)
            if (end < 0) return open
            at = end
        }
        while (at < length) {
            val char = line[at]
            if (language.lineComments.any { line.startsWith(it, at) } && !opensBlockComment(at)) {
                emit(at, length, UiseSyntaxKind.Comment)
                return null
            }
            if (opensBlockComment(at)) {
                val (end, depth) = commentEnd(at + language.blockComment!!.first.length, 1)
                emit(at, if (end < 0) length else end, UiseSyntaxKind.Comment)
                if (end < 0) return SyntaxOpen(language, depth = depth)
                at = end
                continue
            }
            if (language.tripleQuotes && (char == '"' || char == '\'') && isTriple(at, char)) {
                val end = tripleQuoteEnd(at + 3, char)
                emit(at, if (end < 0) length else end, UiseSyntaxKind.Literal)
                if (end < 0) return SyntaxOpen(language, quote = char)
                at = end
                continue
            }
            if (char == '"' || (char == '\'' && language.singleQuotes) || (char == '`' && language.backticks)) {
                val end = stringEnd(at, char)
                emit(at, end, UiseSyntaxKind.Literal)
                at = end
                continue
            }
            at =
                when {
                    language.dialect == SyntaxDialect.Xml && char == '<' -> tag(at)
                    language.dialect == SyntaxDialect.Xml && char == '>' -> {
                        inTag = false
                        at + 1
                    }
                    char.isDigit() -> numberEnd(at).also { emit(at, it, UiseSyntaxKind.Literal) }
                    char.isLetter() || char == '_' -> word(at)
                    else -> at + 1
                }
        }
        return null
    }

    private fun opensBlockComment(at: Int) = language.blockComment?.let { line.startsWith(it.first, at) } == true

    private fun isTriple(at: Int, quote: Char) = at + 3 <= length && line[at + 1] == quote && line[at + 2] == quote

    /** Where the outermost comment ends, or -1 with the depth that stays open. */
    private fun commentEnd(from: Int, openDepth: Int): Pair<Int, Int> {
        val (start, end) = language.blockComment ?: return -1 to openDepth
        var depth = openDepth
        var at = from
        while (at < length) {
            if (language.nestedBlockComments && line.startsWith(start, at)) {
                depth++
                at += start.length
            } else if (line.startsWith(end, at)) {
                depth--
                at += end.length
                if (depth <= 0) return at to 0
            } else {
                at++
            }
        }
        return -1 to depth
    }

    private fun tripleQuoteEnd(from: Int, quote: Char): Int {
        var at = from
        while (at < length) {
            if (line[at] == '\\') {
                at += 2
            } else if (line[at] == quote && isTriple(at, quote)) {
                return at + 3
            } else {
                at++
            }
        }
        return -1
    }

    /** A string that is not closed ends with its line. A doubled quote is a quote in the string, as in SQL. */
    private fun stringEnd(from: Int, quote: Char): Int {
        var at = from + 1
        while (at < length) {
            if (line[at] == '\\') {
                at += 2
            } else if (line[at] == quote) {
                if (at + 1 < length && line[at + 1] == quote) at += 2 else return at + 1
            } else {
                at++
            }
        }
        return length
    }

    private fun digitAt(at: Int) = at < length && line[at].isDigit()

    private fun numberEnd(from: Int): Int {
        var at = from
        if (line[at] == '0' && at + 1 < length && line[at + 1] in "xXoObB") {
            at += 2
            while (at < length && (line[at].isLetterOrDigit() || line[at] == '_')) at++
            return at
        }
        var dot = false
        var exponent = false
        while (at < length) {
            val char = line[at]
            if (char.isDigit() || char == '_') {
                at++
            } else if (char == '.' && !dot && !exponent && digitAt(at + 1)) {
                dot = true
                at++
            } else if ((char == 'e' || char == 'E') && !exponent && digitAt(at + 1)) {
                exponent = true
                at++
            } else if ((char == 'e' || char == 'E') && !exponent && at + 1 < length && line[at + 1] in "+-" && digitAt(at + 2)) {
                exponent = true
                at += 2
            } else {
                break
            }
        }
        while (at < length && line[at] in "uUlLfF") at++
        return at
    }

    private fun tag(from: Int): Int {
        var at = from + 1
        if (at < length && line[at] == '/') at++
        val name = at
        while (at < length && (line[at].isLetterOrDigit() || line[at] in "-:_")) at++
        emit(name, at, UiseSyntaxKind.Keyword)
        inTag = true
        return at
    }

    /** The character after [from] that is not a space, or `null` at the end of the line. */
    private fun next(from: Int): Char? {
        var at = from
        while (at < length && line[at] == ' ') at++
        return line.getOrNull(at)
    }

    private fun word(from: Int): Int {
        val dialect = language.dialect
        var end = from + 1
        while (end < length && (line[end].isLetterOrDigit() || line[end] == '_' || (dialect == SyntaxDialect.Css && line[end] == '-'))) end++
        val following = next(end)
        val byPlace =
            when {
                dialect == SyntaxDialect.Css && from > 0 && line[from - 1] in ".#" -> UiseSyntaxKind.Type
                dialect == SyntaxDialect.Css && following == ':' -> UiseSyntaxKind.Keyword
                dialect == SyntaxDialect.Xml && inTag && following == '=' -> UiseSyntaxKind.Callable
                else -> null
            }
        val kind =
            byPlace ?: language.kindOf(line.substring(from, end)) ?: if (following == '(') UiseSyntaxKind.Callable else null
        if (kind != null) emit(from, end, kind)
        return end
    }

    private fun emitTrimmed(start: Int, end: Int, kind: UiseSyntaxKind): Boolean {
        var from = start
        var to = end
        while (from < to && line[from] == ' ') from++
        while (to > from && line[to - 1] == ' ') to--
        emit(from, to, kind)
        return to > from
    }

    /** What only the start of a line can hold: a target, a label, a key, a section. Returns where the scan goes on. */
    private fun lineStart(): Int {
        val first = line.indexOfFirst { it != ' ' }
        if (first < 0) return 0
        return when (language.dialect) {
            SyntaxDialect.Make -> {
                val colon = line.indexOfFirst { it == ':' || it == '#' }
                // A line that starts with a tab is a command, not a target.
                if (line[0] != '\t' && colon >= 0 && line[colon] == ':' && emitTrimmed(0, colon, UiseSyntaxKind.Callable)) colon + 1 else 0
            }
            SyntaxDialect.Asm -> {
                var end = first
                while (end < length && (line[end].isLetterOrDigit() || line[end] in "_.")) end++
                if (first == 0 && end > 0 && end < length && line[end] == ':') {
                    emit(0, end, UiseSyntaxKind.Callable)
                    end + 1
                } else {
                    0
                }
            }
            SyntaxDialect.Yaml -> yamlKey(first)
            SyntaxDialect.Ini -> iniKey(first)
            else -> 0
        }
    }

    private fun yamlKey(first: Int): Int {
        if (line[first] in "#-") return 0
        for (at in first until length) {
            // A quoted key is a string like any other.
            if (line[at] == '"' || line[at] == '\'') return 0
            if (line[at] == ':' && (at + 1 >= length || line[at + 1] == ' ')) {
                return if (emitTrimmed(first, at, UiseSyntaxKind.Keyword)) at + 1 else 0
            }
        }
        return 0
    }

    private fun iniKey(first: Int): Int {
        if (line[first] == '[') {
            val close = line.indexOf(']', first)
            if (close < 0) return 0
            emit(first, close + 1, UiseSyntaxKind.Type)
            return close + 1
        }
        if (line[first] in "#;") return 0
        val equals = line.indexOf('=', first)
        return if (equals >= 0 && emitTrimmed(first, equals, UiseSyntaxKind.Keyword)) equals + 1 else 0
    }
}
