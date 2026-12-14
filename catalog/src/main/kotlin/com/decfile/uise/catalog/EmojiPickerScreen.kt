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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.emoji.UiseEmoji
import com.decfile.uise.emoji.UiseEmojiPickerSheet
import com.decfile.uise.emoji.UiseEmojiSet
import com.decfile.uise.emoji.UiseReactionBar
import com.decfile.uise.emoji.rememberUiseEmojiCatalog
import com.decfile.uise.emoji.rememberUiseEmojiPickerState
import com.decfile.uise.emoji.uiseQuickReactions
import com.decfile.uise.theme.UiseTheme
import com.decfile.uise.R as UiseR

/** Writing emoji into a text, and reacting to a message. Each has its own recently used emoji. */
@Composable
internal fun EmojiPickerScreen() {
    val writing = rememberUiseEmojiPickerState()
    val reacting = rememberUiseEmojiPickerState()
    val catalog = rememberUiseEmojiCatalog()
    var text by rememberSaveable { mutableStateOf("") }
    // The icon ids of the reactions on the message.
    var reactions by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var recentFirst by rememberSaveable { mutableStateOf(false) }
    var writingSheet by rememberSaveable { mutableStateOf(false) }
    var reactingSheet by rememberSaveable { mutableStateOf(false) }

    fun toggle(emoji: UiseEmoji) {
        val id = emoji.iconId ?: return
        reactions = if (id in reactions) reactions - id else reactions + id
    }

    CatalogScreen {
        SectionTitle("Write")
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Message") },
            trailingIcon = {
                IconButton(onClick = { writingSheet = true }) {
                    UiseIcon(UiseR.drawable.uise_ic_mood_smile, contentDescription = "Emoji")
                }
            },
        )

        SectionTitle("React")
        Surface(color = UiseTheme.colors.surfaceContainer, shape = UiseTheme.shapes.largeShape) {
            Column(
                modifier = Modifier.padding(UiseTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(UiseTheme.spacing.xs),
            ) {
                Text("A message to react to")
                // A reaction arrives as an icon id and is drawn with the emoji of that id.
                Text(reactions.mapNotNull { catalog?.byIconId(it)?.text }.joinToString(" "))
            }
        }
        if (catalog != null) {
            val recent = if (recentFirst) reacting.recent.mapNotNull { catalog.byText(it)?.iconId } else emptyList()
            UiseReactionBar(
                reactions = uiseQuickReactions(recent, catalog),
                onPick = {
                    // The bar has no state of its own, unlike the panel.
                    reacting.pick(it)
                    toggle(it)
                },
                onMore = { reactingSheet = true },
                selected = reactions.toSet(),
            )
        }
        SwitchRow("Recent reactions first in the bar", recentFirst) { recentFirst = it }

        SectionTitle("What the app keeps")
        Text("Writing: ${writing.toSnapshot()}")
        Text("Reacting: ${reacting.toSnapshot()}")
    }

    if (writingSheet) {
        UiseEmojiPickerSheet(
            state = writing,
            onPick = { text += it.text },
            onDismiss = { writingSheet = false },
            catalog = catalog,
        )
    }
    if (reactingSheet) {
        UiseEmojiPickerSheet(
            state = reacting,
            onPick = {
                toggle(it)
                reactingSheet = false
            },
            onDismiss = { reactingSheet = false },
            set = UiseEmojiSet.Reactions,
            catalog = catalog,
        )
    }
}
