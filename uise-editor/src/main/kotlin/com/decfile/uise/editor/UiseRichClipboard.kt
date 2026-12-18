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

@file:Suppress("VisibleForTests")

package com.decfile.uise.editor

import android.content.ClipData
import android.os.PersistableBundle
import androidx.compose.ui.platform.AndroidClipboard
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard

/**
 * The key of the Markdown source that a copy of the editor leaves in the extras of the clip's description, next to the
 * plain text and the HTML. The editor takes it before them: nothing is lost, task states and mentions included.
 */
internal const val UISE_MARKDOWN_EXTRA = "com.decfile.uise.editor.markdown"

/** The selected part of the text of the Formatted mode: [rich] with its formatting, and [plain] as a plain-text app gets it. */
internal data class UiseSelectedRich(
    val rich: UiseRichText,
    val plain: String,
)

/** What the editor has selected, or null when nothing is selected or the mode is not the Formatted one. */
internal fun UiseRichTextEditorState.selectedRich(): UiseSelectedRich? {
    val range = selection
    if (mode != UiseEditingMode.Formatted || range.collapsed) return null
    val whole = richText
    return UiseSelectedRich(sliceRich(whole, range.min, range.max), plainSelection(whole, range.min, range.max))
}

/**
 * The text of [rich] from [start] to [end] for an app that takes only plain text. The field's own copy would put the
 * shown text there, which has its list markers and its zero-width spaces: this has the markers of the lines that the
 * range starts at, with plain spaces, and nothing else added.
 */
internal fun plainSelection(
    rich: UiseRichText,
    start: Int,
    end: Int,
): String {
    val roles = uiseFenceRoles(rich)
    val numbers = listNumbers(rich.lines)
    val result = StringBuilder()
    for (line in rich.lineIndex(start)..rich.lineIndex(end)) {
        val lineStart = rich.lineStart(line)
        if (line > rich.lineIndex(start)) result.append('\n')
        if (lineStart in start until end && roles[line] == UiseFenceRole.None) {
            result.append(listMarker(rich.lines[line], numbers[line]).replace(' ', ' '))
        }
        result.append(rich.text, maxOf(start, lineStart), minOf(end, rich.lineEnd(line)))
    }
    return result.toString()
}

/**
 * The clip of a copy of formatted text: [plain] and the HTML of [rich] as its item, and the Markdown source in the
 * extras of its description. A paste into the editor takes the Markdown; another app takes the HTML or the text.
 */
internal fun uiseRichClip(
    selected: UiseSelectedRich,
    mentionScheme: String?,
): ClipData {
    val clip = ClipData.newHtmlText("", selected.plain, uiseWriteHtml(selected.rich, mentionScheme))
    clip.description.extras = PersistableBundle().apply { putString(UISE_MARKDOWN_EXTRA, uiseWriteMarkdown(selected.rich, mentionScheme)) }
    return clip
}

/**
 * A clip of text that the editor pastes as [markdown] and any other app as [plain], or as [html] when it is given. It is for
 * what an app copies that is not the editor's selection, such as a link to a chat: the editor makes a link of it, and
 * a plain-text app gets the title.
 */
fun uiseFormattedClip(
    plain: String,
    markdown: String,
    html: String? = null,
): ClipData {
    val clip = if (html != null) ClipData.newHtmlText("", plain, html) else ClipData.newPlainText("", plain)
    clip.description.extras = PersistableBundle().apply { putString(UISE_MARKDOWN_EXTRA, markdown) }
    return clip
}

/** The selection that a copy or a cut that goes on now takes. The field keeps it up to date; it is read by [UiseRichClipboard]. */
internal class UiseSelectionCapture {
    var selected: UiseSelectedRich? = null
}

/**
 * The clipboard of the editor's field: puts the formatting on the clipboard where the field copies or cuts plain text.
 *
 * The field copies the shown text and knows nothing of the formatting, and the selection is already collapsed, or its
 * text already deleted, when it sets the clip. So the editor keeps what is selected in [capture] while it is selected,
 * and the clip that the field sets is replaced by the formatted one when its text is that of the selection.
 */
internal class UiseRichClipboard(
    private val inner: AndroidClipboard,
    private val capture: UiseSelectionCapture,
    private val mentionScheme: () -> String?,
) : AndroidClipboard {
    override val clipboardManager: android.content.ClipboardManager get() = inner.clipboardManager

    override suspend fun getClipEntry(): ClipEntry? = inner.getClipEntry()

    override suspend fun setClipEntry(clipEntry: ClipEntry?) {
        val selected = capture.selected
        val shown = clipEntry?.let { plainTextOf(it) }
        val formatted = if (selected != null && shown != null && isSelectionOf(selected, shown)) uiseRichClip(selected, mentionScheme()) else null
        inner.setClipEntry(if (formatted != null) ClipEntry(formatted) else clipEntry)
    }

    private fun plainTextOf(entry: ClipEntry): String? {
        val data = entry.clipData
        if (data.itemCount != 1) return null
        val item = data.getItemAt(0)
        return if (item.htmlText == null && item.uri == null && item.intent == null) item.text?.toString() else null
    }
}

/**
 * Whether [shown], the text that the field copied, is the text of [selected]: its characters in order, with the markers
 * of the lists between them, and a zero-width space for a new line at the edge of an indented line, as the field shows
 * it. A copy of an older selection, which a quick key could make, is not.
 */
internal fun isSelectionOf(
    selected: UiseSelectedRich,
    shown: String,
): Boolean {
    var at = 0
    for (c in selected.rich.text) {
        while (at < shown.length && shown[at] != c && !(c == '\n' && shown[at] == PARAGRAPH_EDGE_CHAR)) at++
        if (at == shown.length) return false
        at++
    }
    return true
}

private const val PARAGRAPH_EDGE_CHAR = '​'

/** [clipboard] with the formatting of the copies of [state], or [clipboard] itself when it is not the platform's. */
internal fun uiseRichClipboardFor(
    clipboard: Clipboard,
    state: UiseRichTextEditorState,
    capture: UiseSelectionCapture,
): Clipboard =
    (clipboard as? AndroidClipboard)?.let { UiseRichClipboard(it, capture) { state.options.mentionScheme } } ?: clipboard
