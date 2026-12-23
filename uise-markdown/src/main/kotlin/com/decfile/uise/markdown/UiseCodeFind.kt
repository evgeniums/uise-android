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

/** The part of a match that is in one row of [UiseCodeView]: a match can go on from a row of a long line to the next. */
internal data class CodeFindPart(val row: Int, val start: Int, val end: Int)

/** Where a query was found in a piece of code; made by [uiseFindInCode] and shown by [UiseCodeView]. */
class UiseCodeMatches internal constructor(
    internal val code: String,
    internal val matches: List<List<CodeFindPart>>,
    /** There are more matches than were taken. */
    val limited: Boolean,
) {
    /** How many matches there are. */
    val count: Int get() = matches.size

    /** The parts of all the matches by their row, each with the number of its match. */
    internal val byRow: Map<Int, List<Pair<Int, CodeFindPart>>> by lazy {
        matches.flatMapIndexed { number, parts -> parts.map { number to it } }.groupBy { it.second.row }
    }
}

/**
 * The places of [query] in [code], in the order of the text; the case of letters is not looked at and matches do not
 * overlap. At most [limit] are taken. It reads the whole text: for a large file call it off the main thread.
 *
 * The search is in the text as [UiseCodeView] shows it, with spaces for tabs.
 */
fun uiseFindInCode(code: String, query: String, limit: Int = UiseMarkdownDefaults.MAX_FIND_MATCHES): UiseCodeMatches {
    val matches = ArrayList<List<CodeFindPart>>()
    if (query.isEmpty()) return UiseCodeMatches(code, matches, limited = false)
    val rows = codeRows(code)
    var first = 0
    while (first < rows.size) {
        // The rows of one line: all but its last go on.
        var last = first
        while (!rows[last].endsLine && last < rows.lastIndex) last++
        val line = if (first == last) rows[first].text else (first..last).joinToString("") { rows[it].text }
        var at = line.indexOf(query, ignoreCase = true)
        while (at >= 0) {
            if (matches.size == limit) return UiseCodeMatches(code, matches, limited = true)
            matches += parts(rows, first, last, at, at + query.length)
            at = line.indexOf(query, at + query.length, ignoreCase = true)
        }
        first = last + 1
    }
    return UiseCodeMatches(code, matches, limited = false)
}

/** [start] until [end] of the line that the rows [first] to [last] make, cut by those rows. */
private fun parts(rows: List<CodeRow>, first: Int, last: Int, start: Int, end: Int): List<CodeFindPart> {
    val parts = ArrayList<CodeFindPart>(1)
    var offset = 0
    for (row in first..last) {
        val length = rows[row].text.length
        val from = (start - offset).coerceAtLeast(0)
        val to = (end - offset).coerceAtMost(length)
        if (from < to) parts += CodeFindPart(row, from, to)
        offset += length
    }
    return parts
}
