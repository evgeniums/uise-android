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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.decfile.uise.theme.UiseTheme

/** Samples of the galleries; the catalog offers them too. */
internal object UiseMarkdownSamples {
    const val INLINE =
        "**Bold**, *italic*, _underlined_, ~~struck~~ and ***~~_all at once_~~***.\n" +
            "Inline `code` and a [link](https://example.com).\n" +
            "Typed: https://example.org/path, www.example.net and someone@example.com.\n" +
            "A mention of @alice, and `https://not.a.link` in code."

    const val LONG_URL =
        "A long address in plain text: https://example.com/a/very/long/path/that/does/not/fit/" +
            "on/one/line/of/a/phone?query=value&other=value"

    const val LISTS =
        "### Plan\n" +
            "1. First\n" +
            "2. Second, a longer item that has to wrap onto another line\n" +
            "   - nested\n" +
            "     - deeper\n" +
            "- [ ] open task\n" +
            "- [x] done task"

    const val QUOTE_AND_CODE =
        "> A quote\n" +
            "> > and a quote in it\n\n" +
            "```kotlin\n" +
            "fun main() {\n" +
            "    println(\"A line of code that is far too long for the width of a phone\")\n" +
            "}\n" +
            "```"

    const val TABLE =
        "# Heading 1\n" +
            "## Heading 2\n" +
            "Text under it.\n\n" +
            "---\n\n" +
            "| Name | Value | Note |\n" +
            "|---|---|---|\n" +
            "| one | **1** | short |\n" +
            "| two | 2 | a longer note that wraps in its column |\n\n" +
            "![an image](https://example.com/image.png) is never loaded."

    /** Too wide even with its long column squeezed: it scrolls. */
    const val WIDE_TABLE =
        "| Day | Start | End | Distance | Height | Route | Guide |\n" +
            "|---|---|---|---|---|---|---|\n" +
            "| Monday | 08:30 | 15:00 | 14 km | 620 m | North gate to the lake hut | Alice |\n" +
            "| Tuesday | 09:00 | 17:30 | 18 km | 940 m | Over the pass, down along the river and back to the village | Bob |"

    const val PYTHON =
        "```python\n# Counts words\ndef count(text: str) -> int:\n    if not text:\n        return 0\n" +
            "    return len(text.split(\" \"))\n```"

    /** Long lines, a tab and a comment over several lines. */
    const val KOTLIN =
        "```kotlin\n/*\n * Prints a line\n * and returns.\n */\nfun main() {\n\tval count = 3 // three\n" +
            "\tprintln(\"A line of code that is far too long for the width of a phone, whatever its font\")\n}\n```"

    const val SMALL_TABLE = "| A | B |\n|---|---|\n| 1 | 2 |"

    /** Hebrew: a list and a quote of a right-to-left message. */
    const val RIGHT_TO_LEFT = "- \u05e9\u05dc\u05d5\u05dd\n- \u05e2\u05d5\u05dc\u05dd\n\n> \u05e6\u05d9\u05d8\u05d5\u05d8"

    const val PLAIN = "  Plain **text** is shown _as it is_,\nwith https://example.com found in it.  "
}

/** The mention scheme of the samples; an app has its own. */
internal const val SAMPLE_MENTION_SCHEME = "app-mention"

/** Finds the `@alice` of the samples as a mention, besides the usual links. */
internal val sampleOptions =
    UiseMarkdownOptions(
        allowedLinkSchemes = UiseDefaultLinkSchemes + SAMPLE_MENTION_SCHEME,
        findLinks = { text ->
            val mentions =
                Regex("@alice\\b").findAll(text).map {
                    UiseTextLink(it.range.first, it.range.last + 1, "$SAMPLE_MENTION_SCHEME:alice")
                }
            uiseFindLinks(text) + mentions
        },
    )

@Composable
internal fun sampleStyle(): UiseMarkdownStyle {
    val tertiary = UiseTheme.colors.tertiary
    val base = UiseMarkdownDefaults.style()
    return remember(base, tertiary) {
        base.copy(
            linkStyle = { url ->
                if (url.startsWith("$SAMPLE_MENTION_SCHEME:")) SpanStyle(color = tertiary, fontWeight = FontWeight.Medium) else null
            },
        )
    }
}

/** A received and, with [both], a sent bubble, as a chat would draw them around the text. */
@Composable
private fun SampleBubbles(text: String, format: UiseTextFormat = UiseTextFormat.Markdown, both: Boolean = true) {
    val spacing = UiseTheme.spacing
    for (sent in listOf(false, true).take(if (both) 2 else 1)) {
        Surface(
            color = if (sent) UiseTheme.colors.primaryContainer else UiseTheme.colors.surfaceContainerHigh,
            shape = UiseTheme.shapes.largeShape,
        ) {
            UiseMarkdownText(
                text = text,
                onLinkClick = {},
                modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.sm),
                format = format,
                options = sampleOptions,
                style = sampleStyle(),
                onExpand = {},
            )
        }
    }
}

@Composable
private fun GalleryColumn(content: @Composable () -> Unit) {
    Surface(color = UiseTheme.colors.surface) {
        Column(
            modifier = Modifier.padding(UiseTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(UiseTheme.spacing.md),
        ) {
            content()
        }
    }
}

/** Inline styles, links, mentions and line breaks, on both bubble colours. */
@Composable
internal fun UiseMarkdownInlineGallery() {
    GalleryColumn { SampleBubbles(UiseMarkdownSamples.INLINE) }
}

/** Lists, task items, quotes and a block of code that scrolls. */
@Composable
internal fun UiseMarkdownBlocksGallery() {
    GalleryColumn {
        SampleBubbles(UiseMarkdownSamples.LISTS, both = false)
        SampleBubbles(UiseMarkdownSamples.QUOTE_AND_CODE)
    }
}

/** Headings, a divider, a table and an image. */
@Composable
internal fun UiseMarkdownTableGallery() {
    GalleryColumn {
        SampleBubbles(UiseMarkdownSamples.TABLE, both = false)
        SampleBubbles(UiseMarkdownSamples.SMALL_TABLE)
    }
}

/** A table that scrolls and code in colours, on both bubble colours. */
@Composable
internal fun UiseMarkdownWideGallery() {
    GalleryColumn {
        SampleBubbles(UiseMarkdownSamples.WIDE_TABLE, both = false)
        SampleBubbles(UiseMarkdownSamples.PYTHON)
    }
}

/** The full-screen view of the first block of [text]. */
@Composable
internal fun UiseBlockViewerGallery(text: String, wrap: Boolean = false) {
    val block = remember(text) { uiseParseMarkdown(text).blocks.first() }
    UiseBlockViewer(block, {}, {}, UiseMarkdownDefaults.style(UiseTheme.colors.onSurface), wrap, {})
}

/** Large emoji, emoji in text, plain text and a short text that keeps its bubble small. */
@Composable
internal fun UiseMarkdownEmojiGallery() {
    GalleryColumn {
        SampleBubbles("👍", both = false)
        SampleBubbles("🔥 ❤️ 🙏", UiseTextFormat.Plain)
        SampleBubbles("Four are text: 🔥🔥🔥🔥", both = false)
        SampleBubbles("Ok", both = false)
        SampleBubbles(UiseMarkdownSamples.PLAIN, UiseTextFormat.Plain, both = false)
        SampleBubbles(UiseMarkdownSamples.LONG_URL, UiseTextFormat.Plain, both = false)
        SampleBubbles(UiseMarkdownSamples.RIGHT_TO_LEFT, both = false)
    }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseMarkdownInlineGalleryPreview() {
    UiseTheme { UiseMarkdownInlineGallery() }
}

@PreviewLightDark
@Composable
private fun UiseMarkdownBlocksGalleryPreview() {
    UiseTheme { UiseMarkdownBlocksGallery() }
}

@PreviewLightDark
@Composable
private fun UiseMarkdownTableGalleryPreview() {
    UiseTheme { UiseMarkdownTableGallery() }
}

@PreviewLightDark
@Composable
private fun UiseMarkdownWideGalleryPreview() {
    UiseTheme { UiseMarkdownWideGallery() }
}

@PreviewLightDark
@Composable
private fun UiseMarkdownEmojiGalleryPreview() {
    UiseTheme { UiseMarkdownEmojiGallery() }
}
