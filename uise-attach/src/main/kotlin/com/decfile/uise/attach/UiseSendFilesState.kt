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

package com.decfile.uise.attach

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/**
 * The state of a [UiseSendFilesScreen]: the items, the options and the comment. It outlives a configuration
 * change and the death of the process.
 */
@Stable
class UiseSendFilesState
internal constructor(val limits: UiseSendLimits, options: UiseSendOptions, comment: TextFieldValue) {
    var items: List<UiseAttachItem> by mutableStateOf(emptyList())
        private set

    var options: UiseSendOptions by mutableStateOf(options)

    private var commentValue by mutableStateOf(cut(comment))

    /**
     * The comment field, with its cursor, so that a caller can offer suggestions for the word being typed and
     * put one in. Text over [UiseSendLimits.maxCommentLength] is cut off.
     */
    var comment: TextFieldValue
        get() = commentValue
        set(value) {
            commentValue = cut(value)
        }

    /** The number of items of the last refused addition, until the message about it has been shown. */
    internal var rejected: Int? by mutableStateOf(null)

    /** How many picked files could not be read, until the message about it has been shown. */
    internal var unreadable: Int? by mutableStateOf(null)

    /** Told of an item that left the list. */
    internal var onRemoved: (UiseAttachItem) -> Unit = {}

    /** How many more items fit. */
    val remaining: Int
        get() = if (limits.maxItems <= 0) Int.MAX_VALUE else maxOf(0, limits.maxItems - items.size)

    /** Whether [item] is shown, and sent, as a photo. */
    fun shownAsPhoto(item: UiseAttachItem): Boolean = !options.asDocuments && limits.isPhoto(item)

    /**
     * Adds [added] after the items already listed, leaving out those listed before. When they do not all fit
     * under the limit, none is added.
     */
    fun add(added: List<UiseAttachItem>): UiseAddResult {
        val uris = items.mapTo(HashSet()) { it.uri }
        val fresh = added.filter { uris.add(it.uri) }
        if (fresh.size > remaining) {
            rejected = fresh.size
            return UiseAddResult.TooMany(fresh.size)
        }

        // An entry whose content was edited keeps its key, so the file it came from may be added once more.
        val keys = items.mapTo(HashSet()) { it.key }
        items =
            items +
                fresh.map { item ->
                    if (keys.add(item.key)) {
                        item
                    } else {
                        var copy = 2
                        while (!keys.add("${item.key}#$copy")) copy++
                        item.copy(key = "${item.key}#$copy")
                    }
                }
        return UiseAddResult.Added(fresh.size)
    }

    fun remove(key: String) {
        val gone = items.firstOrNull { it.key == key } ?: return
        items = items.filterNot { it.key == key }
        onRemoved(gone)
    }

    /** Gives the item of [key] another name. A name that cannot be a file name is refused. */
    fun rename(key: String, name: String): Boolean {
        val trimmed = name.trim()
        if (safeName(trimmed) != trimmed) return false
        items = items.map { if (it.key == key) it.copy(name = trimmed) else it }
        return true
    }

    /** Puts the content of [edited] into the item of [key], which keeps its place and its name. */
    fun replaceImage(key: String, edited: UiseAttachItem) {
        items = items.map { if (it.key == key) edited.copy(key = it.key, name = it.name) else it }
    }

    private fun cut(value: TextFieldValue): TextFieldValue {
        val max = limits.maxCommentLength
        if (max <= 0 || value.text.length <= max) return value
        // Never half of a character that takes two places.
        val end = if (value.text[max - 1].isHighSurrogate()) max - 1 else max
        return TextFieldValue(
            text = value.text.substring(0, end),
            selection = TextRange(minOf(value.selection.start, end), minOf(value.selection.end, end)),
        )
    }

    internal companion object {
        fun saver(limits: UiseSendLimits): Saver<UiseSendFilesState, Any> =
            listSaver(
                save = { state ->
                    val options = state.options
                    listOf(
                        options.fullQuality,
                        options.asDocuments,
                        options.groupItems,
                        options.rememberChoice,
                        state.comment.text,
                        state.comment.selection.start,
                        state.comment.selection.end,
                        state.rejected,
                        ArrayList(state.items.map { it.save() }),
                        state.unreadable,
                    )
                },
                restore = { saved ->
                    val restored =
                        UiseSendFilesState(
                            limits,
                            UiseSendOptions(
                                saved[0] as Boolean,
                                saved[1] as Boolean,
                                saved[2] as Boolean,
                                saved[3] as Boolean,
                            ),
                            TextFieldValue(saved[4] as String, TextRange(saved[5] as Int, saved[6] as Int)),
                        )
                    // As they were, even if the caller's limit has changed since.
                    restored.items = (saved[8] as List<*>).map { restoreItem(it as List<*>) }
                    restored.rejected = saved[7] as Int?
                    restored.unreadable = saved[9] as Int?
                    restored
                },
            )
    }
}

internal fun UiseAttachItem.save(): ArrayList<Any> =
    arrayListOf(uri.toString(), name, mimeType, size, width, height, key)

internal fun restoreItem(saved: List<*>): UiseAttachItem =
    UiseAttachItem(
        uri = Uri.parse(saved[0] as String),
        name = saved[1] as String,
        mimeType = saved[2] as String,
        size = saved[3] as Long,
        width = saved[4] as Int,
        height = saved[5] as Int,
        key = saved[6] as String,
    )

/**
 * A state that starts with [initialItems]. They are under the limit like any addition: too many of them leave
 * the list empty, with the message about it.
 */
@Composable
fun rememberUiseSendFilesState(
    initialItems: List<UiseAttachItem>,
    options: UiseSendOptions = UiseSendOptions(),
    comment: String = "",
    limits: UiseSendLimits = UiseSendLimits(),
): UiseSendFilesState =
    rememberSaveable(saver = UiseSendFilesState.saver(limits)) {
        UiseSendFilesState(limits, options, TextFieldValue(comment, TextRange(comment.length))).apply {
            add(initialItems)
        }
    }
