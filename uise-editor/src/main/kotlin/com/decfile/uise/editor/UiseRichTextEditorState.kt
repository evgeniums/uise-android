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

import android.os.SystemClock
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange

/** How the editor takes its text (desktop `messageeditingmode.hpp:41-46`). */
enum class UiseEditingMode {
    /** Formatted text, edited as it looks. */
    Formatted,

    /** The markdown source, typed as it is. */
    Markdown,

    /** Text without formatting. */
    Plain,
}

/** What the editor allows. */
@Immutable
data class UiseRichTextEditorOptions(
    /**
     * The scheme of the links that are mentions, for example `app-mention`: a mention of `id` is written
     * `[name](app-mention:id)`. Null for no mentions.
     */
    val mentionScheme: String? = null,
    /** The longest text that a paste or an insertion may make, in characters; 0 for no limit. Typing is not limited. */
    val maxLength: Int = 0,
)

/**
 * The state of a rich-text editor: its text with the formatting, its mode, the selection and the undo history.
 * The formatting functions act on the selection, as the toolbar and the selection menu call them.
 *
 * The text is in [textFieldState]. Change it through this state; a change made on [textFieldState] directly is taken
 * as plain typing.
 */
@Stable
class UiseRichTextEditorState internal constructor(
    content: UiseRichText,
    mode: UiseEditingMode,
    val options: UiseRichTextEditorOptions,
    selection: TextRange?,
    private val clock: () -> Long,
) {
    /** An editor holding [markdown], read as the [mode] takes it. */
    constructor(
        markdown: String = "",
        mode: UiseEditingMode = UiseEditingMode.Formatted,
        options: UiseRichTextEditorOptions = UiseRichTextEditorOptions(),
    ) : this(contentOf(markdown, mode, options), mode, options, null, SystemClock::uptimeMillis)

    /** The text of the field, without the formatting. */
    val textFieldState: TextFieldState =
        TextFieldState(content.text, selection ?: TextRange(content.text.length))

    private var stored by mutableStateOf(content)

    /** How the editor takes its text. Change it with [switchMode]. */
    var mode: UiseEditingMode by mutableStateOf(mode)
        private set

    private val history = UiseRichTextHistory()
    private val latch = UiseQueryLatch()

    // Styles chosen at a caret for the text typed there, and the caret they were chosen at.
    private var pending by mutableStateOf<Set<UiseRichStyle>?>(null)
    private var pendingAt by mutableStateOf<TextRange?>(null)

    internal val inputTransformation: InputTransformation = UiseRichTextInput(this)

    /** The text with its formatting. In the Markdown and Plain modes it has none. */
    val richText: UiseRichText
        get() {
            val text = textFieldState.text.toString()
            val model = stored
            return when {
                mode != UiseEditingMode.Formatted -> if (model.text == text && model.spans.isEmpty()) model else UiseRichText(text)
                else -> resync(model, text)
            }
        }

    val selection: TextRange get() = textFieldState.selection

    val canUndo: Boolean get() = history.canUndo

    val canRedo: Boolean get() = history.canRedo

    private fun activePending(): Set<UiseRichStyle>? = pending.takeIf { pendingAt == selection }

    /** What the toolbar shows as on and allows at the selection. Nothing is on outside the Formatted mode. */
    val formatState: UiseRichFormatState
        get() = if (mode == UiseEditingMode.Formatted) formatState(richText, selection, activePending()) else UiseRichFormatState()

    // A plain text has both too: a typed `@username` names a person, and a `#tag` is ordinary text in every mode.
    private fun rawQuery(): UiseEditorQuery? = editorQuery(richText, selection)

    /** The `@name` or `#tag` being typed at the caret, for suggestions, or null. */
    val query: UiseEditorQuery? get() = latch.filter(rawQuery())

    /** Closes the suggestions of the current [query] until the caret is at another one (desktop ME:3496-3504). */
    fun dismissQuery() {
        rawQuery()?.let(latch::dismiss)
    }

    /** A caret move: a query at another place ends the dismissal of the last one. */
    internal fun onSelectionChanged() {
        latch.update(rawQuery())
    }

    // --- Text out ---

    /** The text as markdown: written from the formatting, the source of the Markdown mode, or escaped plain text. */
    fun markdown(): String =
        when (mode) {
            UiseEditingMode.Formatted -> uiseWriteMarkdown(richText, options.mentionScheme)
            UiseEditingMode.Markdown -> textFieldState.text.toString()
            // Desktop ME:5886-5890.
            UiseEditingMode.Plain -> uiseEscapeMarkdown(textFieldState.text.toString())
        }

    /** The text without formatting, as it is in the field. */
    fun plainText(): String = textFieldState.text.toString()

    /** Whether there is nothing but spaces. */
    val isEmpty: Boolean get() = textFieldState.text.isBlank()

    /**
     * Whether the text is to be sent as markdown ([markdown]) rather than as plain text ([plainText]), as on the desktop
     * (`AbstractMessageEditor::hasFormatting`): formatting was applied, or markdown would show the text differently.
     */
    val hasFormatting: Boolean
        get() {
            val text = plainText()
            if (text.isBlank()) return false
            if (mode == UiseEditingMode.Formatted && hasAppliedFormatting(richText)) return true
            return readsAsMarkdown(text, options.mentionScheme)
        }

    // --- Content ---

    /** Replaces the text with [markdown], read as [mode] takes it. The caret goes to the end; the history starts again. */
    fun load(
        markdown: String,
        mode: UiseEditingMode = this.mode,
    ) {
        this.mode = mode
        reset(contentOf(markdown, mode, options))
    }

    /**
     * Switches to [mode]. Leaving the Formatted mode writes the text as markdown, entering it reads the text as
     * markdown; between the other two the text stays. The caret goes to the end, and the history starts again, as
     * the desktop's reload clears its undo stack (desktop ME:6518-6618).
     */
    fun switchMode(mode: UiseEditingMode) {
        if (mode == this.mode) return
        val source = if (this.mode == UiseEditingMode.Formatted) markdown() else plainText()
        load(source, mode)
    }

    /** Empties the editor and its history (desktop ME:5956-5968). */
    fun clear() {
        reset(UiseRichText())
    }

    private fun reset(content: UiseRichText) {
        set(content, TextRange(content.text.length))
        history.clear()
        latch.reset()
    }

    // --- Inline formats ---

    /**
     * Puts [style] (bold, italic, underline, strikethrough or code) on the selection, or takes it off where all of it
     * has it. At a caret it is for the text typed next (desktop ME:7124-7160).
     */
    fun toggle(style: UiseRichStyle) {
        if (mode != UiseEditingMode.Formatted || style is UiseRichStyle.Link || style is UiseRichStyle.Mention) return
        val selection = selection
        if (selection.collapsed) {
            pending = togglePending(activePending() ?: caretStyles(richText, selection.start), style)
            pendingAt = selection
            return
        }
        formatting { rich, range -> UiseEdit(toggleStyle(rich, range.min, range.max, style), range) }
    }

    // --- Line formats ---

    /** Makes the selected lines headings of [level] 1 to 3, or ordinary lines for 0. */
    fun setHeading(level: Int) = formatting { rich, range -> UiseEdit(setHeading(rich, range, level), range) }

    /** Makes the selected lines a list, or ordinary lines when they are such a list already. */
    fun toggleList(numbered: Boolean) = formatting { rich, range -> UiseEdit(toggleList(rich, range, numbered), range) }

    /** Quotes the selected lines, or takes the quote off them. */
    fun toggleQuote() = formatting { rich, range -> UiseEdit(toggleQuote(rich, range), range) }

    /** Moves the selected lines one level deeper ([delta] 1) or shallower (-1) in their list or quote. */
    fun indent(delta: Int) = formatting { rich, range -> UiseEdit(indent(rich, range, delta.coerceIn(-1, 1)), range) }

    /** Takes the formatting off the selected lines, except mentions (desktop ME:8115-8150). */
    fun clearFormatting() = formatting { rich, range -> UiseEdit(clearFormatting(rich, range), range) }

    /** A block of code with [placeholder] selected in it (desktop ME:7285-7321). */
    fun insertCodeBlock(placeholder: String) = formatting { rich, range -> insertCodeBlock(rich, range, placeholder) }

    /** A horizontal rule (desktop ME:7325-7365). */
    fun insertDivider() = formatting { rich, range -> insertDivider(rich, range) }

    // --- Links ---

    /**
     * What a link dialog starts with: the link at the selection, the whole of it, or the selected text for a new one.
     * Null where no link can go: in code, in a mention, or in the Plain mode.
     */
    fun linkRequest(): UiseLinkRequest? =
        when (mode) {
            UiseEditingMode.Formatted -> linkRequest(richText, selection)
            UiseEditingMode.Markdown -> {
                val range = selection
                UiseLinkRequest(plainText().substring(range.min, range.max).replace('\n', ' '), null, range.min, range.max)
            }
            UiseEditingMode.Plain -> null
        }

    /**
     * A link to [url] called [title] in place of what [request] was made for. An address without a scheme gets one
     * (desktop ME:2096-2136). Returns false when nothing was inserted.
     */
    fun insertLink(
        request: UiseLinkRequest,
        url: String,
        title: String,
    ): Boolean {
        val length = textFieldState.text.length
        val start = request.start.coerceIn(0, length)
        val end = request.end.coerceIn(start, length)
        return when (mode) {
            UiseEditingMode.Formatted -> change(limit = true) { rich, _ -> insertLink(rich, start, end, url, title) }
            UiseEditingMode.Markdown -> {
                val href = normalizeLinkHref(url)
                if (href.isEmpty()) return false
                val text = title.ifBlank { url.trim() }.replace('\n', ' ')
                val source = "[" + uiseEscapeMarkdown(text) + "](" + destination(href) + ")"
                change(limit = true) { rich, _ -> UiseEdit(replaceText(rich, start, end, source, emptySet()), TextRange(start + source.length)) }
            }
            UiseEditingMode.Plain -> false
        }
    }

    /** Takes off the links at the selection, never a mention (desktop ME:8154-8243). */
    fun removeLink() = formatting { rich, range -> UiseEdit(removeLink(rich, range), range) }

    // --- Insertions ---

    /**
     * A mention called [text] of [target] in place of the [query] at the caret, or of the selection, with a space
     * after it where none follows (desktop ME:8399-8422). In the Markdown mode its source goes in. Returns false
     * where no mention can go: in code, a link or a mention, in the Plain mode, or without a mention scheme.
     */
    fun insertMention(
        text: String,
        target: String,
        trailingSpace: Boolean = true,
    ): Boolean {
        val scheme = options.mentionScheme ?: return false
        val query = rawQuery()
        return when (mode) {
            UiseEditingMode.Formatted -> change(limit = true) { rich, range -> insertMention(rich, range, query, text, target, trailingSpace) }
            UiseEditingMode.Markdown -> {
                if (text.isBlank() || target.isEmpty() || target.any(::isSpaceChar)) return false
                change(limit = true) { rich, range ->
                    val start = if (query != null && range.collapsed) query.start else range.min
                    var source = "[" + uiseEscapeMarkdown(text.replace('\n', ' ')) + "](" + destination("$scheme:$target") + ")"
                    val next = rich.text.getOrNull(range.max)
                    if (trailingSpace && (next == null || !isSpaceChar(next))) source += " "
                    UiseEdit(replaceText(rich, start, range.max, source, emptySet()), TextRange(start + source.length))
                }
            }
            UiseEditingMode.Plain -> false
        }
    }

    /**
     * The [tag], with or without its `#`, in place of the `#word` at the caret, or of the selection, as one undo step;
     * a space follows it where it ends its line. It is plain text, so it goes in every mode (desktop ME:8534-8563).
     * Returns false where no tag can go, or over the limit.
     */
    fun insertHashtag(
        tag: String,
        trailingSpace: Boolean = true,
    ): Boolean {
        val query = rawQuery()
        val written = "#" + tag.removePrefix("#")
        val inserted = change(limit = true) { rich, range -> insertHashtag(rich, range, query, written, trailingSpace) }
        // With no space after it the caret is still at a `#word`, the one just picked.
        if (inserted) rawQuery()?.let(latch::pick)
        return inserted
    }

    /** [text] in place of the selection, an emoji for example, as one undo step. Returns false over the limit. */
    fun insertText(text: String): Boolean =
        change(limit = true) { rich, range ->
            if (mode == UiseEditingMode.Formatted) {
                insertText(rich, range, text, activePending())
            } else {
                UiseEdit(replaceText(rich, range.min, range.max, text, emptySet()), TextRange(range.min + text.length))
            }
        }

    /**
     * Pastes [content] with its formatting. The Markdown mode takes its markdown source, the Plain mode its text.
     * Returns false, and changes nothing, when the text would pass [UiseRichTextEditorOptions.maxLength]
     * (desktop ME:4786-4814).
     */
    fun paste(content: UiseRichText): Boolean =
        when (mode) {
            UiseEditingMode.Formatted -> change(limit = true) { rich, range -> insertRich(rich, range, content) }
            UiseEditingMode.Markdown -> pastePlain(uiseWriteMarkdown(content, options.mentionScheme))
            UiseEditingMode.Plain -> pastePlain(content.text)
        }

    /** Pastes [html], from a browser or a word processor for example, as [paste] does. */
    fun pasteHtml(html: String): Boolean = paste(uiseRichTextFromHtml(html, options.mentionScheme))

    /** Pastes [text] as it is, markdown included, with the formatting at the caret. */
    fun pastePlain(text: String): Boolean = insertText(text)

    // --- Undo ---

    fun undo() {
        val entry = history.undo(UiseHistoryEntry(richText, selection)) ?: return
        set(entry.rich, entry.selection)
    }

    fun redo() {
        val entry = history.redo(UiseHistoryEntry(richText, selection)) ?: return
        set(entry.rich, entry.selection)
    }

    // --- Inside ---

    private fun formatting(edit: (UiseRichText, TextRange) -> UiseEdit?) {
        if (mode == UiseEditingMode.Formatted) change(limit = false, edit)
    }

    /** Applies [edit] as one undo step. Returns false when it gave nothing, or passed the limit with [limit] set. */
    private fun change(
        limit: Boolean,
        edit: (UiseRichText, TextRange) -> UiseEdit?,
    ): Boolean {
        val rich = richText
        val selection = selection
        val result = edit(rich, selection) ?: return false
        if (limit && options.maxLength > 0 && result.rich.text.length > maxOf(options.maxLength, rich.text.length)) return false
        if (result.rich == rich && result.selection == selection) return true
        history.action(UiseHistoryEntry(rich, selection))
        set(result.rich, result.selection)
        return true
    }

    /** Shows [rich] with [selection], without going through the input transformation. */
    private fun set(
        rich: UiseRichText,
        selection: TextRange,
    ) {
        stored = rich
        textFieldState.edit {
            replaceDiff(this, rich.text)
            this.selection = TextRange(selection.start.coerceIn(0, length), selection.end.coerceIn(0, length))
        }
        pending = null
        pendingAt = null
        latch.update(rawQuery())
    }

    /** An edit of the keyboard, from [UiseRichTextInput]. */
    internal fun onInput(
        before: String,
        selectionBefore: TextRange,
        changes: List<UiseInputChange>,
        after: String,
        selectionAfter: TextRange,
    ): UiseEdit {
        val rich = if (mode == UiseEditingMode.Formatted) resync(stored, before) else UiseRichText(before)
        val result =
            if (mode == UiseEditingMode.Formatted) {
                applyInput(rich, selectionBefore, changes, after, selectionAfter, pending.takeIf { pendingAt == selectionBefore })
            } else {
                UiseEdit(UiseRichText(after), selectionAfter)
            }
        val change = changes.singleOrNull() ?: diffChange(before, after)
        val entry = UiseHistoryEntry(rich, selectionBefore)
        // A mention removed whole is a step of its own, as on the desktop.
        fun mentions(text: UiseRichText) = text.spans.count { it.style is UiseRichStyle.Mention }
        if (mentions(result.rich) < mentions(rich)) {
            history.action(entry)
        } else {
            history.typing(entry, change.start, change.end, change.replacement, result.selection.end, clock())
        }
        stored = result.rich
        pending = null
        pendingAt = null
        latch.update(editorQuery(result.rich, result.selection))
        return result
    }

    companion object {
        /** Saves the text, its formatting, the mode and the selection; the history is not kept. */
        fun saver(options: UiseRichTextEditorOptions = UiseRichTextEditorOptions()): Saver<UiseRichTextEditorState, Any> =
            Saver(
                save = { state ->
                    val saved = encodeRichText(state.richText)
                    arrayListOf(state.mode.ordinal, state.selection.start, state.selection.end, saved.text, saved.numbers, saved.strings)
                },
                restore = { value ->
                    @Suppress("UNCHECKED_CAST")
                    val list = value as List<Any>
                    val rich = decodeRichText(SavedRichText(list[3] as String, list[4] as IntArray, list[5] as ArrayList<String>))
                    UiseRichTextEditorState(
                        rich,
                        UiseEditingMode.entries[list[0] as Int],
                        options,
                        TextRange(list[1] as Int, list[2] as Int),
                        SystemClock::uptimeMillis,
                    )
                },
            )
    }
}

/** An editor state that survives configuration changes, holding [markdown] at first. */
@Composable
fun rememberUiseRichTextEditorState(
    markdown: String = "",
    mode: UiseEditingMode = UiseEditingMode.Formatted,
    options: UiseRichTextEditorOptions = UiseRichTextEditorOptions(),
): UiseRichTextEditorState =
    rememberSaveable(options, saver = UiseRichTextEditorState.saver(options)) {
        UiseRichTextEditorState(markdown, mode, options)
    }

private fun contentOf(
    markdown: String,
    mode: UiseEditingMode,
    options: UiseRichTextEditorOptions,
): UiseRichText =
    if (mode == UiseEditingMode.Formatted) uiseRichTextFromMarkdown(markdown, options.mentionScheme) else UiseRichText(markdown)

/** Whether markdown shows [text] differently from the text itself: its lines, apart from empty ones, or formatting. */
internal fun readsAsMarkdown(
    text: String,
    mentionScheme: String?,
): Boolean {
    val loaded = uiseRichTextFromMarkdown(text, mentionScheme)
    if (hasAppliedFormatting(loaded)) return true
    fun lines(value: String) = value.split('\n').map { it.trim() }.filter { it.isNotEmpty() && it != BLANK_LINE_MARKER }
    return lines(loaded.text) != lines(text)
}

// --- Saving ---

internal class SavedRichText(val text: String, val numbers: IntArray, val strings: ArrayList<String>)

private const val STYLE_BOLD = 0
private const val STYLE_ITALIC = 1
private const val STYLE_UNDERLINE = 2
private const val STYLE_STRIKE = 3
private const val STYLE_CODE = 4
private const val STYLE_LINK = 5
private const val STYLE_MENTION = 6

private const val KIND_PARAGRAPH = 0
private const val KIND_HEADING = 1
private const val KIND_BULLET = 2
private const val KIND_NUMBERED = 3
private const val KIND_DIVIDER = 4
private const val KIND_RAW = 5

/**
 * [rich] as types a saved instance state can hold. The numbers are the count of spans, then three for each span
 * (style, start, end), then five for each line (kind, two values of the kind, quote, continues). The strings are
 * the addresses of links and mentions, in the order of their spans.
 */
internal fun encodeRichText(rich: UiseRichText): SavedRichText {
    val numbers = ArrayList<Int>(1 + rich.spans.size * 3 + rich.lines.size * 5)
    val strings = ArrayList<String>()
    numbers.add(rich.spans.size)
    for (span in rich.spans) {
        val code =
            when (val style = span.style) {
                UiseRichStyle.Bold -> STYLE_BOLD
                UiseRichStyle.Italic -> STYLE_ITALIC
                UiseRichStyle.Underline -> STYLE_UNDERLINE
                UiseRichStyle.Strikethrough -> STYLE_STRIKE
                UiseRichStyle.Code -> STYLE_CODE
                is UiseRichStyle.Link -> STYLE_LINK.also { strings.add(style.url) }
                is UiseRichStyle.Mention -> STYLE_MENTION.also { strings.add(style.target) }
            }
        numbers.add(code)
        numbers.add(span.start)
        numbers.add(span.end)
    }
    for (line in rich.lines) {
        when (val kind = line.kind) {
            UiseLineKind.Paragraph -> numbers.addAll(listOf(KIND_PARAGRAPH, 0, 0))
            is UiseLineKind.Heading -> numbers.addAll(listOf(KIND_HEADING, kind.level, 0))
            is UiseLineKind.Bullet ->
                numbers.addAll(listOf(KIND_BULLET, kind.level, when (kind.checked) { null -> -1; false -> 0; true -> 1 }))
            is UiseLineKind.Numbered -> numbers.addAll(listOf(KIND_NUMBERED, kind.level, kind.start))
            UiseLineKind.Divider -> numbers.addAll(listOf(KIND_DIVIDER, 0, 0))
            UiseLineKind.Raw -> numbers.addAll(listOf(KIND_RAW, 0, 0))
        }
        numbers.add(line.quote)
        numbers.add(if (line.continues) 1 else 0)
    }
    return SavedRichText(rich.text, numbers.toIntArray(), strings)
}

internal fun decodeRichText(saved: SavedRichText): UiseRichText {
    val numbers = saved.numbers
    val strings = saved.strings.iterator()
    var at = 0
    val spanCount = numbers.getOrElse(at++) { 0 }
    val spans =
        List(spanCount) {
            val style =
                when (numbers[at]) {
                    STYLE_BOLD -> UiseRichStyle.Bold
                    STYLE_ITALIC -> UiseRichStyle.Italic
                    STYLE_UNDERLINE -> UiseRichStyle.Underline
                    STYLE_STRIKE -> UiseRichStyle.Strikethrough
                    STYLE_CODE -> UiseRichStyle.Code
                    STYLE_LINK -> UiseRichStyle.Link(strings.next())
                    else -> UiseRichStyle.Mention(strings.next())
                }
            UiseRichSpan(style, numbers[at + 1], numbers[at + 2]).also { at += 3 }
        }
    val lines = ArrayList<UiseLineFormat>()
    while (at + 5 <= numbers.size) {
        val a = numbers[at + 1]
        val b = numbers[at + 2]
        val kind =
            when (numbers[at]) {
                KIND_HEADING -> UiseLineKind.Heading(a)
                KIND_BULLET -> UiseLineKind.Bullet(a, if (b < 0) null else b == 1)
                KIND_NUMBERED -> UiseLineKind.Numbered(a, b)
                KIND_DIVIDER -> UiseLineKind.Divider
                KIND_RAW -> UiseLineKind.Raw
                else -> UiseLineKind.Paragraph
            }
        lines.add(UiseLineFormat(kind, numbers[at + 3], numbers[at + 4] == 1))
        at += 5
    }
    return UiseRichText(saved.text, spans, lines)
}
