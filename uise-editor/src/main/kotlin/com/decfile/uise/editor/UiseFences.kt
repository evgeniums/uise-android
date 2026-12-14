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

/** The part a line plays in a block of code written as literal fences. */
internal enum class UiseFenceRole {
    None,

    /** The line that opens a block. */
    Open,

    /** A line of code. */
    Inside,

    /** The line that closes a block. */
    Close,
}

/** A run of three or more backticks or tildes at the start of a line, indented by less than four spaces. */
private class FenceRun(val char: Char, val length: Int, val rest: String)

private fun fenceRun(line: String): FenceRun? {
    var i = 0
    while (i < line.length && i < 4 && line[i] == ' ') i++
    if (i >= 4 || i >= line.length) return null
    val c = line[i]
    if (c != '`' && c != '~') return null
    var n = 0
    while (i + n < line.length && line[i + n] == c) n++
    return if (n >= 3) FenceRun(c, n, line.substring(i + n)) else null
}

/**
 * The role of every line of [rich]. A block opens at a fence on an ordinary line and closes at a fence of the same
 * character, at least as long, with nothing after it, or with the end of the quote around it. An unclosed block runs
 * to the end. Inside a block, the format of a line does not count: it is all code.
 */
internal fun uiseFenceRoles(rich: UiseRichText): List<UiseFenceRole> {
    val lines = rich.text.split('\n')
    var open: FenceRun? = null
    var openQuote = 0
    return lines.mapIndexed { index, line ->
        val quote = rich.lines[index].quote
        val current = open
        if (current != null && quote == openQuote) {
            val run = fenceRun(line)
            if (run != null && run.char == current.char && run.length >= current.length && run.rest.isBlank()) {
                open = null
                UiseFenceRole.Close
            } else {
                UiseFenceRole.Inside
            }
        } else {
            // Only an ordinary line opens a block: the text of a list item or a heading stays text.
            val run = if (rich.lines[index].kind == UiseLineKind.Paragraph) fenceRun(line) else null
            // The words after backticks must not hold one, or it is inline code.
            if (run != null && (run.char == '~' || '`' !in run.rest)) {
                open = run
                openQuote = quote
                UiseFenceRole.Open
            } else {
                open = null
                UiseFenceRole.None
            }
        }
    }
}

/** The fence that opens a block on [line], as written: the run of backticks or tildes, or null. */
internal fun uiseFenceDelimiter(line: String): String? = fenceRun(line)?.let { run -> run.char.toString().repeat(run.length) }

/** Whether the line that holds [offset] is a part of a block of code, its fences included. */
internal fun uiseInCodeBlock(rich: UiseRichText, offset: Int): Boolean =
    uiseFenceRoles(rich)[rich.lineIndex(offset)] != UiseFenceRole.None
