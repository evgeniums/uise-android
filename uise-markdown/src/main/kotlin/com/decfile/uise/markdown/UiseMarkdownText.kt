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

import android.content.ClipData
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.launch

/**
 * Shows [text]: markdown, or plain text with the links found in it.
 *
 * It is as wide as its content, up to the width it is given. Taps on links go to [onLinkClick]; elsewhere,
 * taps and long presses reach the parent. The text is parsed on the main thread when it changes; a list of
 * long messages can parse them elsewhere with [uiseParseMarkdown] and pass the document.
 *
 * @param largeEmoji draws a text of one to three emoji large ([UiseMarkdownDocument.isEmojiOnly]).
 * @param onCopyCode called by the copy button of a block of code; `null` copies to the clipboard.
 * @param onLinkLongClick called by a long press on a link, which then does not open; to show a menu for the link.
 *   `null` leaves long presses on links to Compose, which opens a link that is held and lifted.
 * @param onCodeClick called by a tap on inline code, with its text, for the caller to copy. `null`: inline code takes no
 *   taps. A long press on it goes to the parent, as elsewhere in the text.
 * @param onCopyTable called by the copy button of a table; `null` copies it as text with tabs and as HTML.
 * @param onExpand called by the expand button of a table or a block of code, for the caller to show it larger. `null`
 *   leaves out the button. [UiseBlockViewerDialog] does. Keep the dialog outside a list of messages, or it closes when the message scrolls away.
 * @param onButtonLongClick called by a long press on a button of a table or a block of code, for the menu of a message.
 */
@Composable
fun UiseMarkdownText(
    text: String,
    onLinkClick: (url: String) -> Unit,
    modifier: Modifier = Modifier,
    format: UiseTextFormat = UiseTextFormat.Markdown,
    options: UiseMarkdownOptions = UiseMarkdownDefaults.Options,
    style: UiseMarkdownStyle = UiseMarkdownDefaults.style(),
    largeEmoji: Boolean = true,
    onCopyCode: ((code: String) -> Unit)? = null,
    onLinkLongClick: ((url: String) -> Unit)? = null,
    onCodeClick: ((code: String) -> Unit)? = null,
    onCopyTable: ((table: UiseMarkdownBlock.Table) -> Unit)? = null,
    onExpand: ((block: UiseMarkdownBlock) -> Unit)? = null,
    onButtonLongClick: (() -> Unit)? = null,
) {
    val document = remember(text, format, options) { uiseParseMarkdown(text, format, options) }
    UiseMarkdownText(
        document,
        onLinkClick,
        modifier,
        style,
        largeEmoji,
        onCopyCode,
        onLinkLongClick,
        onCodeClick,
        onCopyTable,
        onExpand,
        onButtonLongClick,
    )
}

/** Shows a [document] made by [uiseParseMarkdown]; see the overload that takes a text. */
@Composable
fun UiseMarkdownText(
    document: UiseMarkdownDocument,
    onLinkClick: (url: String) -> Unit,
    modifier: Modifier = Modifier,
    style: UiseMarkdownStyle = UiseMarkdownDefaults.style(),
    largeEmoji: Boolean = true,
    onCopyCode: ((code: String) -> Unit)? = null,
    onLinkLongClick: ((url: String) -> Unit)? = null,
    onCodeClick: ((code: String) -> Unit)? = null,
    onCopyTable: ((table: UiseMarkdownBlock.Table) -> Unit)? = null,
    onExpand: ((block: UiseMarkdownBlock) -> Unit)? = null,
    onButtonLongClick: (() -> Unit)? = null,
) {
    if (largeEmoji && document.isEmojiOnly) {
        UiseLargeEmoji(document.emojiOnly, style, modifier)
        return
    }
    val scope =
        rememberMarkdownScope(
            style,
            onLinkClick,
            onCopyCode,
            onLinkLongClick,
            onCodeClick,
            onCopyTable,
            onExpand,
            onButtonLongClick,
        )
    // Lists, quotes and tables follow the direction of the text, as `dir="auto"` does in a browser: an English
    // message keeps its markers on the left in a right-to-left app.
    val direction = remember(document) { firstStrongDirection(document.plainText()) }
    CompositionLocalProvider(LocalLayoutDirection provides (direction ?: LocalLayoutDirection.current)) {
        MarkdownBlocks(document.blocks, scope, modifier)
    }
}

/** What the blocks of a text share. The callbacks always call the latest ones given. */
@Composable
internal fun rememberMarkdownScope(
    style: UiseMarkdownStyle,
    onLinkClick: (url: String) -> Unit,
    onCopyCode: ((code: String) -> Unit)?,
    onLinkLongClick: ((url: String) -> Unit)?,
    onCodeClick: ((code: String) -> Unit)?,
    onCopyTable: ((table: UiseMarkdownBlock.Table) -> Unit)?,
    onExpand: ((block: UiseMarkdownBlock) -> Unit)?,
    onButtonLongClick: (() -> Unit)?,
): MarkdownScope {
    val currentLinkClick by rememberUpdatedState(onLinkClick)
    val copy = onCopyCode ?: rememberClipboardCopy()
    val currentCopy by rememberUpdatedState(copy)
    val currentLongClick by rememberUpdatedState(onLinkLongClick)
    val longClicks = onLinkLongClick != null
    val currentCodeClick by rememberUpdatedState(onCodeClick)
    val codeClicks = onCodeClick != null
    val currentCopyTable by rememberUpdatedState(onCopyTable ?: rememberClipboardCopyTable())
    val currentExpand by rememberUpdatedState(onExpand)
    val expands = onExpand != null
    val currentButtonLongClick by rememberUpdatedState(onButtonLongClick)
    val buttonLongClicks = onButtonLongClick != null
    return remember(style, longClicks, codeClicks, expands, buttonLongClicks) {
            MarkdownScope(
                style,
                onLink = { currentLinkClick(it) },
                onCopy = { currentCopy(it) },
                onLinkLongClick = if (longClicks) ({ url -> currentLongClick?.invoke(url) }) else null,
                onCodeClick = if (codeClicks) ({ code -> currentCodeClick?.invoke(code) }) else null,
                onCopyTable = { currentCopyTable(it) },
                onExpand = if (expands) ({ block -> currentExpand?.invoke(block) }) else null,
                onButtonLongClick = if (buttonLongClicks) ({ currentButtonLongClick?.invoke() }) else null,
            )
        }
}

/** The direction of the first letter that has one, or `null` for a text of digits and signs only. */
internal fun firstStrongDirection(text: String): LayoutDirection? {
    var index = 0
    while (index < text.length) {
        val codePoint = text.codePointAt(index)
        when (Character.getDirectionality(codePoint)) {
            Character.DIRECTIONALITY_LEFT_TO_RIGHT -> return LayoutDirection.Ltr
            Character.DIRECTIONALITY_RIGHT_TO_LEFT, Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC ->
                return LayoutDirection.Rtl
        }
        index += Character.charCount(codePoint)
    }
    return null
}

@Composable
internal fun rememberClipboardCopy(): (String) -> Unit {
    val clipboard = LocalClipboard.current
    val coroutines = rememberCoroutineScope()
    return remember(clipboard, coroutines) {
        { code -> coroutines.launch { clipboard.setClipEntry(ClipData.newPlainText("code", code).toClipEntry()) } }
    }
}

/** The table for a text field, a spreadsheet and an app that takes HTML. */
@Composable
internal fun rememberClipboardCopyTable(): (UiseMarkdownBlock.Table) -> Unit {
    val clipboard = LocalClipboard.current
    val coroutines = rememberCoroutineScope()
    return remember(clipboard, coroutines) {
        { table ->
            coroutines.launch {
                clipboard.setClipEntry(ClipData.newHtmlText("table", table.toTabSeparated(), table.toHtml()).toClipEntry())
            }
        }
    }
}

/** One row of emoji at [UiseMarkdownStyle.largeEmojiSize], whatever the font scale. */
@Composable
private fun UiseLargeEmoji(emoji: List<String>, style: UiseMarkdownStyle, modifier: Modifier) {
    val density = LocalDensity.current
    // Through the density's own converter: from Android 14 large font scales are not linear.
    val fontSize = with(density) { style.largeEmojiSize.toSp() }
    val text = TextStyle(fontSize = fontSize, lineHeight = fontSize * LARGE_EMOJI_LINE_HEIGHT)
    Row(modifier.semantics(mergeDescendants = true) {}) {
        emoji.forEach { Text(it, style = text) }
    }
}

/** A line a little taller than the font, because an emoji glyph is a little larger than the font size. */
private const val LARGE_EMOJI_LINE_HEIGHT = 1.2f
