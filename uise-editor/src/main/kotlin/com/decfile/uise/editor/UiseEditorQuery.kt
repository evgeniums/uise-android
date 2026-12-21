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

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange

/**
 * A word being typed that asks for suggestions: `@name` for a mention or `#tag`. [start] is the index of the
 * [trigger], [prefix] what follows it up to the caret.
 */
@Immutable
data class UiseEditorQuery(val trigger: Char, val start: Int, val prefix: String)

private const val MAX_QUERY_CHARS = 64

internal fun isHashtagWordChar(c: Char): Boolean = c.isLetterOrDigit() || c == '_'

/** The query at the caret, or null. None in code, a link or a mention, or with a selection. */
internal fun editorQuery(rich: UiseRichText, selection: TextRange): UiseEditorQuery? {
    if (!selection.collapsed) return null
    val caret = selection.start
    val text = rich.text
    if (uiseInCodeBlock(rich, caret)) return null
    val before =
        rich.spans.filter { it.start < caret && it.end >= caret }.map { it.style }
    if (before.any { it is UiseRichStyle.Link || it is UiseRichStyle.Mention || it == UiseRichStyle.Code }) return null
    return mentionQuery(text, caret) ?: hashtagQuery(text, caret)
}

private fun mentionQuery(text: String, caret: Int): UiseEditorQuery? {
    var i = caret
    while (i > 0 && !isSpaceChar(text[i - 1]) && text[i - 1] != '@') i--
    if (i == 0 || text[i - 1] != '@') return null
    val at = i - 1
    if (at > 0 && !isSpaceChar(text[at - 1])) return null
    val prefix = text.substring(at + 1, caret)
    return if (prefix.length > MAX_QUERY_CHARS) null else UiseEditorQuery('@', at, prefix)
}

private fun hashtagQuery(text: String, caret: Int): UiseEditorQuery? {
    var i = caret
    while (i > 0 && isHashtagWordChar(text[i - 1])) i--
    if (i == 0 || text[i - 1] != '#') return null
    val hash = i - 1
    if (hash > 0 && text[hash - 1].isLetterOrDigit()) return null
    val prefix = text.substring(i, caret)
    return if (prefix.length > MAX_QUERY_CHARS) null else UiseEditorQuery('#', hash, prefix)
}

/**
 * Keeps a query the user dismissed closed while it stays on the same trigger. The state is a snapshot state, so a
 * query read in a composable shows or hides as it changes.
 */
internal class UiseQueryLatch {
    private var dismissed by mutableStateOf<UiseEditorQuery?>(null)
    private var picked by mutableStateOf<UiseEditorQuery?>(null)

    fun dismiss(query: UiseEditorQuery) {
        dismissed = query
    }

    /** A tag was picked and [query] is what it left at the caret: nothing to suggest until that word changes. */
    fun pick(query: UiseEditorQuery) {
        picked = query
    }

    private fun isDismissed(query: UiseEditorQuery): Boolean =
        dismissed?.let { it.trigger == query.trigger && it.start == query.start } == true

    /** [query], or null when it is the dismissed one or what a pick just left. */
    fun filter(query: UiseEditorQuery?): UiseEditorQuery? = query?.takeUnless { isDismissed(it) || it == picked }

    /** Told the query after each change: a query at another place ends the dismissal (desktop ME:3496-3504). */
    fun update(query: UiseEditorQuery?) {
        if (query != null && !isDismissed(query)) dismissed = null
        if (query != picked) picked = null
    }

    fun reset() {
        dismissed = null
        picked = null
    }
}
