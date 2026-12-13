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

import androidx.compose.runtime.Immutable

/** How a text is read. */
enum class UiseTextFormat {
    /** The text is shown as it is; links are found in it. */
    Plain,

    /** CommonMark with tables, strikethrough and task lists. Every new line is a visible line break. */
    Markdown,
}

/** A style of a run of text. */
enum class UiseInlineStyle { Bold, Italic, Underline, Strikethrough, Code }

/** [style] over the characters from [start] up to, not including, [end]. */
@Immutable
data class UiseStyleRange(val style: UiseInlineStyle, val start: Int, val end: Int)

/** A link to [url] over the characters from [start] up to, not including, [end]. */
@Immutable
data class UiseTextLink(val start: Int, val end: Int, val url: String)

/** The text of one paragraph, heading or table cell. Line breaks are `\n` characters in [text]. */
@Immutable
data class UiseInlineText(
    val text: String,
    val styles: List<UiseStyleRange> = emptyList(),
    val links: List<UiseTextLink> = emptyList(),
)

/** One item of a list. [checked] is `null` unless the item is a task. */
@Immutable
data class UiseListItem(val blocks: List<UiseMarkdownBlock>, val checked: Boolean? = null)

/** A part of a text that is laid out on its own. */
sealed interface UiseMarkdownBlock {
    @Immutable
    data class Paragraph(val content: UiseInlineText) : UiseMarkdownBlock

    /** A heading of [level] 1 to 6. */
    @Immutable
    data class Heading(val level: Int, val content: UiseInlineText) : UiseMarkdownBlock

    /** A block of code. [language] is the word after the opening fence, if there is one. */
    @Immutable
    data class Code(val code: String, val language: String? = null) : UiseMarkdownBlock

    @Immutable
    data class Quote(val blocks: List<UiseMarkdownBlock>) : UiseMarkdownBlock

    /** A list; an [ordered] one counts from [start]. */
    @Immutable
    data class ListBlock(val items: List<UiseListItem>, val ordered: Boolean = false, val start: Int = 1) :
        UiseMarkdownBlock

    /** A table. Every row has as many cells as [header]. */
    @Immutable
    data class Table(val header: List<UiseInlineText>, val rows: List<List<UiseInlineText>>) : UiseMarkdownBlock

    data object Divider : UiseMarkdownBlock
}

/** A parsed text, see [uiseParseMarkdown]. */
@Immutable
data class UiseMarkdownDocument(
    val blocks: List<UiseMarkdownBlock>,
    /**
     * The emoji of a text that is nothing but one to three of them, otherwise empty. They are drawn large;
     * a chat usually also leaves out the bubble then.
     */
    val emojiOnly: List<String> = emptyList(),
) {
    val isEmojiOnly: Boolean get() = emojiOnly.isNotEmpty()

    /** The text without any formatting, one line per paragraph, list item or table row. For previews. */
    fun plainText(): String = buildString { appendBlocks(blocks) }.trimEnd('\n')

    private fun StringBuilder.appendBlocks(blocks: List<UiseMarkdownBlock>) {
        for (block in blocks) {
            when (block) {
                is UiseMarkdownBlock.Paragraph -> appendLine(block.content.text)
                is UiseMarkdownBlock.Heading -> appendLine(block.content.text)
                is UiseMarkdownBlock.Code -> appendLine(block.code)
                is UiseMarkdownBlock.Quote -> appendBlocks(block.blocks)
                is UiseMarkdownBlock.ListBlock -> block.items.forEach { appendBlocks(it.blocks) }
                is UiseMarkdownBlock.Table ->
                    (listOf(block.header) + block.rows).forEach { row ->
                        appendLine(row.joinToString(" ") { it.text })
                    }
                UiseMarkdownBlock.Divider -> Unit
            }
        }
    }
}
