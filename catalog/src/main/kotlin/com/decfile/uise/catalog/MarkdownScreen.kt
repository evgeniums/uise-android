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

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import com.decfile.uise.markdown.UiseBlockViewerDialog
import com.decfile.uise.markdown.UiseDefaultLinkSchemes
import com.decfile.uise.markdown.UiseMarkdownBlock
import com.decfile.uise.markdown.UiseMarkdownDefaults
import com.decfile.uise.markdown.UiseMarkdownOptions
import com.decfile.uise.markdown.UiseMarkdownText
import com.decfile.uise.markdown.UiseTextFormat
import com.decfile.uise.markdown.UiseTextLink
import com.decfile.uise.markdown.uiseFindLinks
import com.decfile.uise.markdown.uiseParseMarkdown
import com.decfile.uise.theme.UiseTheme
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** A scheme of the catalog's own, to show that the caller decides which links exist and how they look. */
private const val MENTION_SCHEME = "catalog-mention"

private val mentionOptions =
    UiseMarkdownOptions(
        allowedLinkSchemes = UiseDefaultLinkSchemes + MENTION_SCHEME,
        findLinks = { text ->
            uiseFindLinks(text) +
                Regex("@[a-z]+\\b").findAll(text).map {
                    UiseTextLink(it.range.first, it.range.last + 1, "$MENTION_SCHEME:${it.value.drop(1)}")
                }
        },
    )

private val presets =
    listOf(
        "Inline" to
            "**Bold**, *italic*, _underline_, ~~struck~~ and `code`.\n" +
            "A [link](https://example.com), https://example.org, www.example.net, me@example.com, @alice.\n" +
            "A [script](javascript:alert(1)) link stays text.",
        "Blocks" to
            "# Heading\n## Smaller heading\n\n> A quote\n>> nested\n\n" +
            "1. One\n2. Two\n   - inner\n   - [x] done\n   - [ ] open\n\n---\n\n" +
            "```kotlin\nfun main() {\n    println(\"A line of code that is much longer than the screen is wide\")\n}\n```",
        "Table" to
            "| Name | Role | Note |\n|---|---|---|\n| Alice | Owner | A longer note that wraps |\n| Bob | Member | — |",
        "Wide table" to
            "| Day | From | To | km | Up | Water | Note |\n|---|---|---|---|---|---|---|\n" +
            "| Saturday | North gate | The lake hut | 14 | 620 m | at the hut | Start early, the last bus back leaves at six |\n" +
            "| Sunday | The lake hut | South station | 18 | 210 m | twice | Flat after the pass |",
        "Long code" to
            "```python\n# Adds the kilometres of each day\n" +
            (1..40).joinToString("\n") { "total_$it = sum(day.km for day in days if day.number <= $it)  # up to day $it" } +
            "\n```",
        "Emoji" to "🔥❤️🙏",
        "Hebrew" to "- שלום\n- עולם\n\n> ציטוט",
        "Hostile" to "> ".repeat(60) + "deep\n\n" + "[".repeat(2000) + "\n\n" + "*a ".repeat(2000),
    )

@Composable
internal fun MarkdownScreen() {
    var text by rememberSaveable { mutableStateOf(presets.first().second) }
    var markdown by rememberSaveable { mutableStateOf(true) }
    var largeEmoji by rememberSaveable { mutableStateOf(true) }
    var sent by rememberSaveable { mutableStateOf(false) }
    // Repeats the text, to try long messages without typing them.
    var repeat by rememberSaveable { mutableIntStateOf(1) }
    var event by rememberSaveable { mutableStateOf("Tap a link, or hold the bubble") }
    var expanded by remember { mutableStateOf<UiseMarkdownBlock?>(null) }

    val format = if (markdown) UiseTextFormat.Markdown else UiseTextFormat.Plain
    val source = if (repeat == 1) text else List(repeat) { text }.joinToString("\n\n")
    val parsed =
        remember(source, format) {
            val start = System.nanoTime()
            val document = uiseParseMarkdown(source, format, mentionOptions)
            document to (System.nanoTime() - start) / NANOS_PER_MILLI
        }
    val tertiary = UiseTheme.colors.tertiary
    val base = UiseMarkdownDefaults.style()
    val style =
        remember(base, tertiary) {
            base.copy(
                linkStyle = { url ->
                    if (url.startsWith("$MENTION_SCHEME:")) SpanStyle(color = tertiary, fontWeight = FontWeight.Medium) else null
                },
            )
        }

    CatalogScreen {
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm),
        ) {
            presets.forEach { (title, preset) ->
                FilterChip(selected = text == preset, onClick = { text = preset }, label = { Text(title) })
            }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = if (sent) Alignment.CenterEnd else Alignment.CenterStart) {
            val document = parsed.first
            val bare = largeEmoji && document.isEmojiOnly
            Surface(
                color =
                    when {
                        bare -> UiseTheme.colors.background
                        sent -> UiseTheme.colors.primaryContainer
                        else -> UiseTheme.colors.surfaceContainerHigh
                    },
                shape = UiseTheme.shapes.largeShape,
                modifier =
                    Modifier.padding(start = if (sent) UiseTheme.spacing.xxl else 0.dp, end = if (sent) 0.dp else UiseTheme.spacing.xxl)
                        .combinedClickable(onLongClick = { event = "Long press on the bubble" }, onClick = {}),
            ) {
                UiseMarkdownText(
                    document,
                    onLinkClick = { event = "Link: $it" },
                    modifier = Modifier.padding(UiseTheme.spacing.md),
                    style = style,
                    largeEmoji = largeEmoji,
                    onCopyCode = { event = "Copied ${it.length} characters of code" },
                    onExpand = { expanded = it },
                )
            }
        }
        Text(event, style = UiseTheme.typography.caption)
        Text("${source.length} characters, parsed in ${parsed.second} ms", style = UiseTheme.typography.caption)
        OutlinedTextField(value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm)) {
            FilterChip(selected = markdown, onClick = { markdown = true }, label = { Text("Markdown") })
            FilterChip(selected = !markdown, onClick = { markdown = false }, label = { Text("Plain") })
        }
        SwitchRow("Large emoji without a bubble", largeEmoji) { largeEmoji = it }
        SwitchRow("Sent bubble", sent) { sent = it }
        Text("Text repeated $repeat times")
        Slider(value = repeat.toFloat(), onValueChange = { repeat = it.roundToInt() }, valueRange = 1f..MAX_REPEAT)
    }
    expanded?.let { block ->
        UiseBlockViewerDialog(block, onDismissRequest = { expanded = null }, onLinkClick = { event = "Link: $it" })
    }
}

private const val NANOS_PER_MILLI = 1_000_000L
private const val MAX_REPEAT = 400f
