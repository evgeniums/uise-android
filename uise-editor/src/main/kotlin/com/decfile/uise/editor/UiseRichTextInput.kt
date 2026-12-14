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

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.ui.text.TextRange

/** What the keyboard did: [start] to [end] of the text before it became [replacement]. */
internal data class UiseInputChange(val start: Int, val end: Int, val replacement: String)

/** The one change that turns [before] into [after]: what lies between their common start and end. */
internal fun diffChange(before: String, after: String): UiseInputChange {
    var prefix = 0
    val shorter = minOf(before.length, after.length)
    while (prefix < shorter && before[prefix] == after[prefix]) prefix++
    if (prefix > 0 && before[prefix - 1].isHighSurrogate()) prefix--
    var suffix = 0
    while (suffix < shorter - prefix && before[before.length - 1 - suffix] == after[after.length - 1 - suffix]) suffix++
    if (suffix > 0 && after[after.length - suffix].isLowSurrogate()) suffix--
    return UiseInputChange(prefix, before.length - suffix, after.substring(prefix, after.length - suffix))
}

/**
 * [rich] with the text changed to [text] by plain typing at the place where the two differ: for a text that was
 * changed without the editor, so that the two are the same again.
 */
internal fun resync(rich: UiseRichText, text: String): UiseRichText {
    if (rich.text == text) return rich
    val change = diffChange(rich.text, text)
    return replaceText(rich, change.start, change.end, change.replacement, caretStyles(rich, change.start))
}

/**
 * The editor's answer to what the keyboard did. [changes] are the changes of the text field, in the text before
 * them; [newText] and [newSelection] what the keyboard left. Where the editor's rules change the edit (a mention is
 * kept whole, Enter on an empty item leaves the list...), the text of the result differs from [newText].
 */
internal fun applyInput(
    rich: UiseRichText,
    selectionBefore: TextRange,
    changes: List<UiseInputChange>,
    newText: String,
    newSelection: TextRange,
    pending: Set<UiseRichStyle>?,
): UiseEdit {
    // Several changes at once (rare: an input method that rewrites two places) are taken as the one around them.
    val change = changes.singleOrNull() ?: diffChange(rich.text, newText)
    val edit = userEdit(rich, selectionBefore, change.start, change.end, change.replacement, pending)
    // Where the rules kept the keyboard's text, the keyboard's selection stands: its composing word goes on.
    return if (edit.rich.text == newText) UiseEdit(edit.rich, newSelection) else edit
}

/** Sets [buffer] to [text], changing only the part between what they have in common at both ends. */
internal fun replaceDiff(buffer: TextFieldBuffer, text: String) {
    val change = diffChange(buffer.asCharSequence().toString(), text)
    if (change.start != change.end || change.replacement.isNotEmpty()) buffer.replace(change.start, change.end, change.replacement)
}

/** Takes every edit of the keyboard to the editor's model, and changes it where the editor's rules say so. */
internal class UiseRichTextInput(private val state: UiseRichTextEditorState) : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        if (changes.changeCount == 0) return
        val before = originalText.toString()
        val after = asCharSequence().toString()
        // A keyboard that takes the focus may write the word at the caret again as it was: nothing to record.
        if (after == before) return
        val list =
            List(changes.changeCount) { index ->
                val original = changes.getOriginalRange(index)
                val range = changes.getRange(index)
                UiseInputChange(original.min, original.max, after.substring(range.min, range.max))
            }
        val result = state.onInput(before, originalSelection, list, after, selection)
        if (result.rich.text != after) replaceDiff(this, result.rich.text)
        selection = TextRange(result.selection.start.coerceIn(0, length), result.selection.end.coerceIn(0, length))
    }
}
