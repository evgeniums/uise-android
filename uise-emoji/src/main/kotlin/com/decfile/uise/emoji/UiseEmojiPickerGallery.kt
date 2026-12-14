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

package com.decfile.uise.emoji

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseTheme

/**
 * The picker browsing, searching, finding nothing and offering reactions, the skin tones of an emoji, and the
 * reaction bar.
 */
@Composable
internal fun UiseEmojiPickerGallery() {
    val context = LocalContext.current
    // Read at once, not in the background: a preview and a screenshot are taken at the first frame.
    val catalog = remember(context) { UiseEmojiCatalog.loadNow(context).filtered(UiseSystemEmojiAvailability()) }
    val recent = UiseEmojiPickerState(recent = listOf("🚀", "🇫🇷"), variants = mapOf("👍" to "👍🏽"))
    val spacing = UiseTheme.spacing
    Surface(color = UiseTheme.colors.surface) {
        Column(modifier = Modifier.padding(vertical = spacing.md), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            @Composable
            fun panel(height: Dp, set: UiseEmojiSet = UiseEmojiSet.All, query: String = "") {
                UiseEmojiPanelContent(recent, {}, Modifier.fillMaxWidth().height(height), set, catalog, query)
                HorizontalDivider()
            }
            panel(320.dp)
            panel(200.dp, query = "hea")
            panel(150.dp, query = "qqqq")
            panel(250.dp, set = UiseEmojiSet.Reactions)

            Column(
                modifier = Modifier.padding(horizontal = spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                UiseEmojiTones(recent.preferred(catalog.find("👍", UiseEmojiSet.All)!!)) {}
                val reactions = uiseQuickReactions(emptyList(), catalog)
                UiseReactionBar(reactions, {}, {})
                UiseReactionBar(reactions, {}, {}, selected = setOf("heart", "fire"))
            }
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseEmojiPickerGalleryPreview() {
    UiseTheme { UiseEmojiPickerGallery() }
}
