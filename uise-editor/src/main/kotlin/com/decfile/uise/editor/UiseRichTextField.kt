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

import android.content.ClipData
import android.content.Context
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.TransferableContent
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.contextmenu.builder.item
import androidx.compose.foundation.text.contextmenu.modifier.appendTextContextMenuComponents
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import com.decfile.uise.markdown.UiseMarkdownDefaults
import com.decfile.uise.markdown.UiseMarkdownStyle
import com.decfile.uise.theme.UiseTheme

/** One item that the editor adds to the text selection menu. */
internal class UiseRichTextMenuItem(val key: String, val label: String, val action: () -> Unit)

/**
 * The items the editor adds to the selection menu: the styles, Link and Clear formatting in the Formatted mode with
 * a selection, Link in the Markdown mode.
 */
internal fun richTextMenuItems(
    state: UiseRichTextEditorState,
    labels: (UiseRichTextToolbarButton) -> String,
    onLinkRequest: (UiseLinkRequest) -> Unit,
): List<UiseRichTextMenuItem> {
    if (state.selection.collapsed || state.mode == UiseEditingMode.Plain) return emptyList()
    val items = ArrayList<UiseRichTextMenuItem>()
    fun add(
        button: UiseRichTextToolbarButton,
        action: () -> Unit,
    ) {
        items.add(UiseRichTextMenuItem("uise-editor-${button.name}", labels(button), action))
    }
    if (state.mode == UiseEditingMode.Formatted) {
        add(UiseRichTextToolbarButton.Bold) { state.toggle(UiseRichStyle.Bold) }
        add(UiseRichTextToolbarButton.Italic) { state.toggle(UiseRichStyle.Italic) }
        add(UiseRichTextToolbarButton.Underline) { state.toggle(UiseRichStyle.Underline) }
        add(UiseRichTextToolbarButton.Strikethrough) { state.toggle(UiseRichStyle.Strikethrough) }
        add(UiseRichTextToolbarButton.InlineCode) { state.toggle(UiseRichStyle.Code) }
    }
    state.linkRequest()?.let { request -> add(UiseRichTextToolbarButton.Link) { onLinkRequest(request) } }
    if (state.mode == UiseEditingMode.Formatted) add(UiseRichTextToolbarButton.ClearFormatting) { state.clearFormatting() }
    return items
}

/**
 * Takes what is pasted or dropped into the editor: formatted text with its formatting, plain text as it is, and
 * files ([Uri]s without text) to [onAttachments]. The Markdown that a copy of the editor leaves in the clip is taken
 * before its HTML, and that before its text. Returns false when the editor refused the text, over its limit.
 */
internal fun pasteInto(
    state: UiseRichTextEditorState,
    clip: ClipData,
    context: Context,
    onAttachments: (List<Uri>) -> Unit,
): Boolean {
    val items = List(clip.itemCount) { clip.getItemAt(it) }
    val files = items.filter { it.text == null && it.htmlText == null }.mapNotNull { it.uri }
    if (files.isNotEmpty()) onAttachments(files)
    val item = items.firstOrNull { it.text != null || it.htmlText != null } ?: return true
    val html = item.htmlText
    val markdown = clip.description.extras?.getString(UISE_MARKDOWN_EXTRA)
    return if (markdown != null && state.mode != UiseEditingMode.Plain) {
        if (state.mode == UiseEditingMode.Formatted) {
            pasteMarkdown(state, markdown)
        } else {
            state.pastePlain(markdown)
        }
    } else if (html != null && state.mode != UiseEditingMode.Plain) {
        state.pasteHtml(html)
    } else {
        val text = item.coerceToText(context)?.toString().orEmpty()
        // An anchor of a mention that came as plain text (a link shared from another app, an older clip) is still a link.
        if (state.mode == UiseEditingMode.Formatted && isOnlyMentionLinks(text, state.options.mentionScheme)) {
            pasteMarkdown(state, text)
        } else {
            state.pastePlain(text)
        }
    }
}

/**
 * Pastes [markdown] as formatted text. The parser drops the spaces at its end, and a link to a chat is copied with one so that the text goes on
 * after it: the space is put back, outside the link.
 */
private fun pasteMarkdown(
    state: UiseRichTextEditorState,
    markdown: String,
): Boolean {
    val pasted = state.paste(uiseRichTextFromMarkdown(markdown, state.options.mentionScheme))
    if (pasted && markdown.isNotEmpty() && markdown.last() == ' ') state.pastePlain(" ")
    return pasted
}

/** Whether [text] is nothing but one or more Markdown links to `scheme:target`, with spaces between them. */
internal fun isOnlyMentionLinks(
    text: String,
    scheme: String?,
): Boolean {
    if (scheme == null) return false
    val link = "\\[[^\\]\\n]*]\\(<?${Regex.escape(scheme)}:[^)>\\s]*>?\\)"
    return Regex("\\s*$link(\\s*$link)*\\s*").matches(text)
}

/**
 * A text field that edits formatted text, with [UiseRichTextToolbar] above or below it. It draws the formatting as
 * a message shows it: styles, headings, lists, quotes with their bars, blocks of code on their slab, dividers.
 *
 * - Enter is a new line. Ctrl+Z and Ctrl+Shift+Z (or Ctrl+Y) of a hardware keyboard undo and redo.
 * - The selection menu has the styles, Link and Clear formatting.
 * - A paste keeps the formatting of HTML (from a browser, a word processor, a mail) and takes plain text as it is.
 *   Files go to [onAttachmentsPasted]. A paste over [UiseRichTextEditorOptions.maxLength] is refused whole and
 *   reported to [onInsertRejected].
 * - A copy or a cut in the Formatted mode puts the formatting on the clipboard: the HTML and the text for other apps,
 *   and the Markdown for a paste back into the editor, which loses nothing.
 *
 * @param placeholder shown while the text is empty.
 * @param onLinkRequest called by Link in the selection menu, as by the toolbar.
 * @param style the look of the formatting, as the messages show it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UiseRichTextField(
    state: UiseRichTextEditorState,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    onLinkRequest: (UiseLinkRequest) -> Unit = {},
    onInsertRejected: () -> Unit = {},
    onAttachmentsPasted: (List<Uri>) -> Unit = {},
    style: UiseMarkdownStyle = UiseMarkdownDefaults.style(),
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.MultiLine(),
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val contentColor = LocalContentColor.current
    val context = LocalContext.current
    val look =
        remember(style, contentColor) {
            UiseRichTextLook(
                linkColor = style.linkColor,
                codeFontFamily = style.codeFontFamily,
                codeBackground = style.codeBackground,
                codeBlockColor = contentColor,
                quoteColor = contentColor.copy(alpha = contentColor.alpha * style.quoteTextAlpha),
                markerColor = contentColor.copy(alpha = contentColor.alpha * MARKER_ALPHA),
                linkStyle = style.linkStyle,
            )
        }
    val output = remember(state, look) { UiseRichTextOutput(state, look) }
    // Each paragraph in the direction of its text, as messages draw it: a Hebrew line starts on the right.
    val textStyle = style.textStyle.merge(TextStyle(color = contentColor, textDirection = TextDirection.Content))
    val scroll = rememberScrollState()
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }

    val currentLinkRequest by rememberUpdatedState(onLinkRequest)
    val currentRejected by rememberUpdatedState(onInsertRejected)
    val currentAttachments by rememberUpdatedState(onAttachmentsPasted)
    val receiver =
        remember(state, context) {
            ReceiveContentListener { content: TransferableContent ->
                if (!pasteInto(state, content.clipEntry.clipData, context) { currentAttachments(it) }) currentRejected()
                null
            }
        }
    val labels = UiseRichTextToolbarButton.entries.associateWith { stringResource(it.label) }

    // A move of the caret to another @ ends the dismissal of the last suggestions.
    LaunchedEffect(state) { snapshotFlow { state.selection }.collect { state.onSelectionChanged() } }

    // The field collapses the selection, or deletes the selected text, before it sets the clip of a copy or a cut.
    // So the selection is kept with its formatting while it lasts, and the clipboard of the field puts it on the clip.
    val capture = remember(state) { UiseSelectionCapture() }
    LaunchedEffect(capture) { snapshotFlow { state.selectedRich() }.collect { capture.selected = it } }
    val clipboard = LocalClipboard.current
    val richClipboard = remember(clipboard, state, capture) { uiseRichClipboardFor(clipboard, state, capture) }

    CompositionLocalProvider(LocalClipboard provides richClipboard) {
        BasicTextField(
            state = state.textFieldState,
            modifier =
                modifier
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown || !event.isCtrlPressed) return@onPreviewKeyEvent false
                        when {
                            event.key == Key.Z && event.isShiftPressed -> state.redo()
                            event.key == Key.Z -> state.undo()
                            event.key == Key.Y -> state.redo()
                            else -> return@onPreviewKeyEvent false
                        }
                        true
                    }.contentReceiver(receiver)
                    .appendTextContextMenuComponents {
                        val items = richTextMenuItems(state, { labels.getValue(it) }) { currentLinkRequest(it) }
                        if (items.isNotEmpty()) separator()
                        for (menuItem in items) {
                            item(menuItem.key, menuItem.label) {
                                menuItem.action()
                                close()
                            }
                        }
                    },
            inputTransformation = state.inputTransformation,
            outputTransformation = output,
            textStyle = textStyle,
            lineLimits = lineLimits,
            keyboardOptions = keyboardOptions,
            cursorBrush = SolidColor(UiseTheme.colors.primary),
            scrollState = scroll,
            onTextLayout = { result -> layout = result() },
            decorator = { innerTextField ->
                // The text is laid out as wide as the field, so that a right-to-left line ends at its edge and the blocks
                // drawn behind it line up with it.
                Box(
                    propagateMinConstraints = true,
                    modifier =
                    Modifier
                        .clipToBounds()
                        .drawBehind {
                            val result = layout ?: return@drawBehind
                            translate(top = -scroll.value.toFloat()) { drawBlocks(state.richText, state.mode == UiseEditingMode.Formatted, result, style, textStyle) }
                        },
                ) {
                    if (placeholder != null && state.textFieldState.text.isEmpty()) {
                        Text(placeholder, style = textStyle.merge(TextStyle(color = contentColor.copy(alpha = PLACEHOLDER_ALPHA))))
                    }
                    innerTextField()
                }
            },
        )
    }
}

private const val MARKER_ALPHA = 0.6f
private const val PLACEHOLDER_ALPHA = 0.5f

/**
 * Draws what lies behind the text: the bars of quotes, the slabs of blocks of code and the dividers. [layout] is
 * of the shown text, whose lines are those of [rich], with list markers when [formatted].
 */
private fun DrawScope.drawBlocks(
    rich: UiseRichText,
    formatted: Boolean,
    layout: TextLayoutResult,
    style: UiseMarkdownStyle,
    textStyle: TextStyle,
) {
    val starts = shownLineStarts(rich, formatted)
    // A frame between an edit and its layout: nothing to draw from.
    if (starts.last() != layout.layoutInput.text.length) return
    val lines = rich.lines.size
    val em = if (textStyle.fontSize.isSpecified) textStyle.fontSize.toPx() else 16.dp.toPx()
    val barWidth = UiseMarkdownDefaults.QuoteBarWidth.toPx()
    val roles = uiseFenceRoles(rich)
    // The side a line starts on is that of its paragraph's direction, not the screen's.
    fun x(
        line: Int,
        start: Float,
        width: Float,
    ) = if (layout.getParagraphDirection(starts[line]) == ResolvedTextDirection.Rtl) size.width - start - width else start

    fun lineEnd(line: Int) = if (line + 1 < lines) starts[line + 1] - 1 else starts[lines]

    fun top(line: Int) = layout.getLineTop(layout.getLineForOffset(starts[line]))

    fun bottom(line: Int) = layout.getLineBottom(layout.getLineForOffset(lineEnd(line)))

    var line = 0
    while (line < rich.lines.size) {
        val format = rich.lines[line]
        val indent = format.quote * LEVEL_INDENT_EM * em
        if (roles[line] != UiseFenceRole.None) {
            // One slab for the whole block, fences included.
            var last = line
            while (last + 1 < rich.lines.size && roles[last + 1] != UiseFenceRole.None && roles[last] != UiseFenceRole.Close) last++
            val width = size.width - indent
            drawRoundRect(
                style.codeBlockBackground,
                topLeft = Offset(x(line, indent, width), top(line)),
                size = Size(width, bottom(last) - top(line)),
                cornerRadius = CornerRadius(4.dp.toPx()),
            )
            for (each in line..last) drawQuoteBars(rich.lines[each].quote, top(each), bottom(each), em, barWidth, style) { start, width -> x(each, start, width) }
            line = last + 1
            continue
        }
        drawQuoteBars(format.quote, top(line), bottom(line), em, barWidth, style) { start, width -> x(line, start, width) }
        if (format.kind == UiseLineKind.Divider) {
            val y = (top(line) + bottom(line)) / 2
            val width = size.width - indent
            drawRect(
                style.dividerColor,
                topLeft = Offset(x(line, indent, width), y),
                size = Size(width, UiseMarkdownDefaults.DividerThickness.toPx()),
            )
        }
        line++
    }
}

private fun DrawScope.drawQuoteBars(
    quote: Int,
    top: Float,
    bottom: Float,
    em: Float,
    barWidth: Float,
    style: UiseMarkdownStyle,
    x: (Float, Float) -> Float,
) {
    for (level in 0 until quote) {
        val start = level * LEVEL_INDENT_EM * em + QUOTE_BAR_INSET_EM * em
        drawRect(style.quoteBarColor, topLeft = Offset(x(start, barWidth), top), size = Size(barWidth, bottom - top))
    }
}

private const val QUOTE_BAR_INSET_EM = 0.2f
