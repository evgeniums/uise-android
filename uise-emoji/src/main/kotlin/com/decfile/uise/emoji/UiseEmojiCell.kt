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

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseTheme

/** An emoji as a picture: its size does not follow the font scale of the device. */
@Composable
internal fun UiseEmojiGlyph(text: String, size: Dp) {
    val fontSize = with(LocalDensity.current) { size.toSp() }
    Text(
        text = text,
        style = TextStyle(fontSize = fontSize, color = UiseTheme.colors.onSurface),
        maxLines = 1,
        softWrap = false,
        // What it means is said by the button around it, not by the character.
        modifier = Modifier.clearAndSetSemantics {},
    )
}

/**
 * One emoji of a grid. A tap picks it in its chosen tone; when it has tones, a long press offers them all.
 *
 * @param emoji in the chosen tone.
 */
@Composable
internal fun UiseEmojiCell(
    emoji: UiseEmoji,
    onPick: (UiseEmoji) -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    var tonesShown by remember { mutableStateOf(false) }
    val tonable = emoji.tones.isNotEmpty()
    val skinTone = stringResource(R.string.uise_emoji_skin_tone)
    val mark = UiseTheme.colors.outline
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(UiseEmojiPickerDefaults.CellSize)
                .testTag(tag)
                .combinedClickable(
                    role = Role.Button,
                    onClick = { onPick(emoji) },
                    onLongClickLabel = skinTone.takeIf { tonable },
                    onLongClick = if (tonable) ({ tonesShown = true }) else null,
                ).semantics {
                    contentDescription = emoji.name
                    if (tonable) {
                        customActions = listOf(CustomAccessibilityAction(skinTone) { true.also { tonesShown = true } })
                    }
                }.then(
                    if (tonable) {
                        // A small triangle in the lower corner at the end: there is more behind a long press.
                        Modifier.drawBehind {
                            val side = 6.dp.toPx()
                            val inset = 4.dp.toPx()
                            val right = layoutDirection == LayoutDirection.Ltr
                            val x = if (right) size.width - inset else inset
                            val y = size.height - inset
                            drawPath(
                                Path().apply {
                                    moveTo(x, y)
                                    lineTo(x, y - side)
                                    lineTo(if (right) x - side else x + side, y)
                                    close()
                                },
                                mark,
                            )
                        }
                    } else {
                        Modifier
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        UiseEmojiGlyph(emoji.text, UiseEmojiPickerDefaults.EmojiSize)
        if (tonesShown) {
            UiseEmojiTonePopup(
                emoji = emoji,
                onPick = {
                    tonesShown = false
                    onPick(it)
                },
                onDismiss = { tonesShown = false },
            )
        }
    }
}

/** The background of what is chosen, in a grid and in a bar. */
@Composable
internal fun Modifier.uiseChosen(chosen: Boolean): Modifier =
    if (chosen) background(UiseTheme.colors.secondaryContainer, UiseTheme.shapes.mediumShape) else this
