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

package com.decfile.uise.catalog

import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.editor.UiseLinkDialog
import com.decfile.uise.editor.UiseLinkRequest
import com.decfile.uise.editor.UiseRichTextEditorOptions
import com.decfile.uise.editor.UiseRichTextField
import com.decfile.uise.editor.UiseRichTextToolbar
import com.decfile.uise.editor.rememberUiseRichTextEditorState
import com.decfile.uise.emoji.UiseEmojiPanel
import com.decfile.uise.emoji.rememberUiseEmojiPickerState
import com.decfile.uise.markdown.UiseDefaultLinkSchemes
import com.decfile.uise.markdown.UiseMarkdownOptions
import com.decfile.uise.markdown.UiseMarkdownText
import com.decfile.uise.theme.UiseTheme
import com.decfile.uise.R as UiseR

private const val EDITOR_MENTION_SCHEME = "catalog-mention"

private val editorPeople = listOf("alice" to "Alice", "bob" to "Bob", "carol" to "Carol")

private val editorOptions = UiseRichTextEditorOptions(mentionScheme = EDITOR_MENTION_SCHEME, maxLength = 4096)

private val renderOptions = UiseMarkdownOptions(allowedLinkSchemes = UiseDefaultLinkSchemes + EDITOR_MENTION_SCHEME)

private const val EDITOR_SAMPLE =
    "**Bold**, *italic*, _underline_, ~~struck~~ and `code`.\n\n" +
        "- one\n- two\n  - nested\n\n" +
        "> A quote\n\n" +
        "```\nval answer = 42\n```\n\n" +
        "A [link](https://example.com) and [Alice](catalog-mention:alice)."

/** The texts of the "Load sample" menu. */
private val editorSamples =
    listOf(
        "Everything" to EDITOR_SAMPLE,
        "Headings and lists" to
            "# Heading 1\n\n## Heading 2\n\n### Heading 3\n\n" +
            "1. first\n2. second\n   - nested\n\n- [ ] open task\n- [x] done task",
        "Quotes, a divider and a table" to
            "> A quote\n>\n> > and a quote in it\n\n---\n\n| Name | Value |\n|---|---|\n| one | 1 |",
        "Hebrew" to "\u05e9\u05dc\u05d5\u05dd \u05e2\u05d5\u05dc\u05dd\n\n- \u05e9\u05dc\u05d5\u05dd\n- \u05e2\u05d5\u05dc\u05dd\n\n> \u05e6\u05d9\u05d8\u05d5\u05d8",
        "A long text" to (1..40).joinToString("\n\n") { "Line $it of a long text" },
        "Empty" to "",
    )

/**
 * The editor as a composer holds it: the markdown it writes, and that markdown as a message, above the toolbar and
 * the field. Type @ for three names; the emoji button puts the emoji panel in place of the keyboard.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RichTextEditorScreen() {
    val context = LocalContext.current
    val state = rememberUiseRichTextEditorState(EDITOR_SAMPLE, options = editorOptions)
    var link by remember { mutableStateOf<UiseLinkRequest?>(null) }
    var samples by remember { mutableStateOf(false) }
    val markdown = state.markdown()

    // The emoji panel takes the place of the keyboard, at its height; the keyboard coming back closes the panel.
    val keyboard = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    var emoji by remember { mutableStateOf(false) }
    var keyboardHeight by remember { mutableStateOf(280.dp) }
    val imeVisible = WindowInsets.isImeVisible
    val imeHeight = with(density) { (WindowInsets.ime.getBottom(this) - WindowInsets.navigationBars.getBottom(this)).toDp() }
    if (imeHeight > keyboardHeight) keyboardHeight = imeHeight
    LaunchedEffect(imeVisible) { if (imeVisible) emoji = false }
    val emojiState = rememberUiseEmojiPickerState()

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(UiseTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm),
        ) {
            Box {
                TextButton(onClick = { samples = true }) { Text("Load sample") }
                DropdownMenu(expanded = samples, onDismissRequest = { samples = false }) {
                    for ((name, sample) in editorSamples) {
                        DropdownMenuItem(
                            text = { Text(name) },
                            onClick = {
                                samples = false
                                state.load(sample)
                            },
                        )
                    }
                }
            }
            Text("As a message", style = UiseTheme.typography.material.labelLarge)
            UiseMarkdownText(markdown, onLinkClick = {}, options = renderOptions)
            HorizontalDivider()
            Text("Markdown (${if (state.hasFormatting) "formatted" else "plain"})", style = UiseTheme.typography.material.labelLarge)
            Text(markdown, fontFamily = FontFamily.Monospace, style = UiseTheme.typography.material.bodySmall)
        }
        val query = state.query
        if (query != null && query.trigger == '@') {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = UiseTheme.spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm),
            ) {
                for ((id, name) in editorPeople.filter { it.second.startsWith(query.prefix, ignoreCase = true) }) {
                    AssistChip(onClick = { state.insertMention(name, id) }, label = { Text(name) })
                }
            }
        }
        Surface(color = UiseTheme.colors.surfaceContainer) {
            Column {
                UiseRichTextToolbar(state, onLinkRequest = { link = it }, onMentionRequest = { state.insertText("@") })
                Row(verticalAlignment = Alignment.Bottom) {
                    UiseRichTextField(
                        state,
                        Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp, max = 220.dp)
                            .padding(start = UiseTheme.spacing.md, top = UiseTheme.spacing.sm, bottom = UiseTheme.spacing.sm),
                        placeholder = "Message",
                        onLinkRequest = { link = it },
                        onInsertRejected = { Toast.makeText(context, "Too long to paste", Toast.LENGTH_SHORT).show() },
                        onAttachmentsPasted = { Toast.makeText(context, "${it.size} files pasted", Toast.LENGTH_SHORT).show() },
                    )
                    IconToggleButton(
                        checked = emoji,
                        onCheckedChange = { open ->
                            emoji = open
                            if (open) keyboard?.hide() else keyboard?.show()
                        },
                    ) {
                        UiseIcon(UiseR.drawable.uise_ic_mood_smile, contentDescription = "Emoji")
                    }
                }
                if (emoji) {
                    UiseEmojiPanel(
                        state = emojiState,
                        onPick = { state.insertText(it.text) },
                        modifier = Modifier.fillMaxWidth().height(keyboardHeight),
                    )
                }
            }
        }
    }
    link?.let { request ->
        UiseLinkDialog(
            request,
            onConfirm = { url, title ->
                state.insertLink(request, url, title)
                link = null
            },
            onDismiss = { link = null },
        )
    }
}
