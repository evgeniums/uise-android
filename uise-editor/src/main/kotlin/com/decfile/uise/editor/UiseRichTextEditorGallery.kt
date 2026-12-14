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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseTheme

/** Samples of the galleries. */
internal object UiseRichTextEditorSamples {
    const val MENTION_SCHEME = "app-mention"

    const val INLINE =
        "**Bold**, *italic*, _underline_, ~~struck~~ and `code`; ***~~_all at once_~~***.\n" +
            "A [link](https://example.com) and a mention of [Alice](app-mention:alice)."

    const val HEADINGS_AND_LISTS =
        "# Heading 1\n\n## Heading 2\n\n### Heading 3\n\n" +
            "- one\n- two, a longer item that wraps onto another line\n  - nested\n    - deeper\n\n" +
            "1. first\n2. second\n\n" +
            "- [ ] open task\n- [x] done task"

    const val BLOCKS =
        "> A quote\n>\n> > and a quote in it\n\n" +
            "```\nfun main() {\n    println(\"code\")\n}\n```\n\n" +
            "---\n\n" +
            "| Name | Value |\n|---|---|\n| one | 1 |"

    const val MARKDOWN_SOURCE = "**Bold** and a [link](https://example.com)\n\n> quoted\n\n```\nval x = 1\n```"

    const val PLAIN = "Plain text: **stars** and _lines_ stay as they are."

    val LONG = (1..12).joinToString("\n\n") { "Line $it of a long text that scrolls in the field" }

    /** Hebrew: a list and a quote. */
    const val RIGHT_TO_LEFT = "- \u05e9\u05dc\u05d5\u05dd\n- \u05e2\u05d5\u05dc\u05dd\n\n> \u05e6\u05d9\u05d8\u05d5\u05d8"
}

private val sampleOptions = UiseRichTextEditorOptions(mentionScheme = UiseRichTextEditorSamples.MENTION_SCHEME)

/** A toolbar and a field as a composer holds them, with the caret at [caret] of the text. */
@Composable
internal fun UiseRichTextEditorSample(
    markdown: String,
    modifier: Modifier = Modifier,
    mode: UiseEditingMode = UiseEditingMode.Formatted,
    caret: Int? = null,
    toolbar: Boolean = true,
    placeholder: String? = null,
    maxHeight: Dp = Dp.Unspecified,
) {
    val state =
        remember(markdown, mode) {
            UiseRichTextEditorState(markdown, mode, sampleOptions).also { state ->
                if (caret != null) state.textFieldState.edit { selection = TextRange(caret.coerceAtMost(length)) }
            }
        }
    Surface(modifier, color = UiseTheme.colors.surfaceContainer, shape = UiseTheme.shapes.largeShape) {
        Column {
            if (toolbar) UiseRichTextToolbar(state, onLinkRequest = {}, onClose = {}, onMentionRequest = {})
            UiseRichTextField(
                state,
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp, max = maxHeight)
                    .padding(horizontal = UiseTheme.spacing.md, vertical = UiseTheme.spacing.sm),
                placeholder = placeholder,
                onLinkRequest = {},
            )
        }
    }
}

@Composable
private fun GalleryColumn(content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = UiseTheme.colors.surface) {
        Column(
            modifier = Modifier.padding(UiseTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(UiseTheme.spacing.md),
        ) {
            content()
        }
    }
}

/** An empty field with its placeholder, and inline styles, a link and a mention with the caret in bold. */
@Composable
internal fun UiseRichTextEditorInlineGallery() {
    GalleryColumn {
        UiseRichTextEditorSample("", placeholder = "Message")
        UiseRichTextEditorSample(UiseRichTextEditorSamples.INLINE, caret = 2)
    }
}

/** Headings, lists, tasks, quotes, a block of code, a divider and a table kept as its source. */
@Composable
internal fun UiseRichTextEditorBlocksGallery() {
    GalleryColumn {
        UiseRichTextEditorSample(UiseRichTextEditorSamples.HEADINGS_AND_LISTS, toolbar = false)
        UiseRichTextEditorSample(UiseRichTextEditorSamples.BLOCKS, toolbar = false)
    }
}

/** The Markdown and Plain modes with the formatting greyed, a long text that scrolls, and a right-to-left text. */
@Composable
internal fun UiseRichTextEditorModesGallery() {
    GalleryColumn {
        UiseRichTextEditorSample(UiseRichTextEditorSamples.MARKDOWN_SOURCE, mode = UiseEditingMode.Markdown)
        UiseRichTextEditorSample(UiseRichTextEditorSamples.PLAIN, mode = UiseEditingMode.Plain)
        UiseRichTextEditorSample(UiseRichTextEditorSamples.LONG, toolbar = false, maxHeight = 96.dp)
        UiseRichTextEditorSample(UiseRichTextEditorSamples.RIGHT_TO_LEFT, toolbar = false)
    }
}

/** A toolbar over a short text, for the screenshots of its open menus. */
@Composable
internal fun UiseRichTextToolbarMenuGallery() {
    GalleryColumn { UiseRichTextEditorSample("A title", caret = 3) }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseRichTextEditorInlineGalleryPreview() {
    UiseTheme { UiseRichTextEditorInlineGallery() }
}

@PreviewLightDark
@Composable
private fun UiseRichTextEditorBlocksGalleryPreview() {
    UiseTheme { UiseRichTextEditorBlocksGallery() }
}

@PreviewLightDark
@Composable
private fun UiseRichTextEditorModesGalleryPreview() {
    UiseTheme { UiseRichTextEditorModesGallery() }
}
