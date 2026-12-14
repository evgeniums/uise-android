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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.theme.UiseTheme
import com.decfile.uise.R as UiseR

private const val BAR_SECTION = "bar"

/**
 * The compact form of the picker: a row of reactions and a button for all others, as shown over a message.
 *
 * @param reactions what to offer, for example [uiseQuickReactions]; made for up to about nine.
 * @param onPick a reaction was tapped, a chosen one too: the caller sets or unsets it.
 * @param onMore opens the full picker, with [UiseEmojiSet.Reactions].
 * @param selected the icon ids of the reactions the user already has on the message; they are highlighted.
 */
@Composable
fun UiseReactionBar(
    reactions: List<UiseEmoji>,
    onPick: (UiseEmoji) -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Set<String> = emptySet(),
) {
    val size = UiseEmojiPickerDefaults.ReactionCellSize
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = UiseTheme.colors.surfaceContainerHigh,
        shadowElevation = 3.dp,
    ) {
        Row(modifier = Modifier.padding(UiseTheme.spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            // On a screen too narrow for full size the reactions shrink, so that all of them stay in view.
            Row(modifier = Modifier.weight(1f, fill = false)) {
                reactions.forEach { emoji ->
                    val chosen = emoji.iconId != null && emoji.iconId in selected
                    Box(
                        modifier =
                            Modifier
                                .weight(1f, fill = false)
                                .sizeIn(maxWidth = size, maxHeight = size)
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .uiseChosen(chosen)
                                .testTag(UiseEmojiPickerDefaults.cellTag(BAR_SECTION, emoji.base))
                                .clickable(role = Role.Button) { onPick(emoji) }
                                .semantics {
                                    contentDescription = emoji.name
                                    this.selected = chosen
                                },
                        contentAlignment = Alignment.Center,
                    ) {
                        UiseEmojiGlyph(emoji.text, 26.dp)
                    }
                }
            }
            val more = stringResource(R.string.uise_emoji_more_reactions)
            Box(
                modifier =
                    Modifier
                        .size(size)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onMore)
                        .semantics { contentDescription = more },
                contentAlignment = Alignment.Center,
            ) {
                UiseIcon(UiseR.drawable.uise_ic_chevron_down, contentDescription = null)
            }
        }
    }
}
