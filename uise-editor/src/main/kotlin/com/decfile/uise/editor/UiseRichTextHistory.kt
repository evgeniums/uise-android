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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange

/** The editor at one moment, as undo brings it back. */
internal data class UiseHistoryEntry(val rich: UiseRichText, val selection: TextRange)

/**
 * The undo and redo steps of the editor. The text field's own history does not know the formatting, so the editor
 * keeps its own.
 *
 * Every action (a format, a paste, a mention, an emoji...) is one step. Typing is one step until a pause of
 * [pauseMillis], a move of the caret, or the first letter after a space: undo takes back a word at a time.
 */
internal class UiseRichTextHistory(
    private val limit: Int = 100,
    private val pauseMillis: Long = 1000,
) {
    private val undoSteps = ArrayDeque<UiseHistoryEntry>()
    private val redoSteps = ArrayDeque<UiseHistoryEntry>()

    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set

    // The typing that the last step takes back, while more typing joins it.
    private var typingOpen = false
    private var typingCaret = 0
    private var typingAt = 0L
    private var typingEndedWithSpace = false

    private fun push(entry: UiseHistoryEntry) {
        undoSteps.addLast(entry)
        if (undoSteps.size > limit) undoSteps.removeFirst()
        redoSteps.clear()
        update()
    }

    private fun update() {
        canUndo = undoSteps.isNotEmpty()
        canRedo = redoSteps.isNotEmpty()
    }

    /** An action changed the editor from [before]. */
    fun action(before: UiseHistoryEntry) {
        typingOpen = false
        push(before)
    }

    /**
     * Typing changed the editor from [before]: [start] to [end] of its text became [inserted], at [now] milliseconds,
     * leaving the caret at [caret].
     */
    fun typing(
        before: UiseHistoryEntry,
        start: Int,
        end: Int,
        inserted: String,
        caret: Int,
        now: Long,
    ) {
        val joins =
            typingOpen &&
                now - typingAt <= pauseMillis &&
                start <= typingCaret &&
                end >= typingCaret &&
                !(typingEndedWithSpace && inserted.isNotEmpty() && !isSpaceChar(inserted.first()))
        if (!joins) push(before)
        typingOpen = true
        typingCaret = caret
        typingAt = now
        typingEndedWithSpace = inserted.isNotEmpty() && isSpaceChar(inserted.last())
    }

    /** The step before [current], or null; [current] becomes the redo step. */
    fun undo(current: UiseHistoryEntry): UiseHistoryEntry? {
        val entry = undoSteps.removeLastOrNull() ?: return null
        redoSteps.addLast(current)
        typingOpen = false
        update()
        return entry
    }

    /** The step that undo took back, or null; [current] becomes an undo step again. */
    fun redo(current: UiseHistoryEntry): UiseHistoryEntry? {
        val entry = redoSteps.removeLastOrNull() ?: return null
        undoSteps.addLast(current)
        typingOpen = false
        update()
        return entry
    }

    fun clear() {
        undoSteps.clear()
        redoSteps.clear()
        typingOpen = false
        update()
    }
}
