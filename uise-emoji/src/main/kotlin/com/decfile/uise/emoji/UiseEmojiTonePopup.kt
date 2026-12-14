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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.decfile.uise.theme.UiseTheme

private val TONE_NAMES =
    listOf(
        R.string.uise_emoji_tone_light,
        R.string.uise_emoji_tone_medium_light,
        R.string.uise_emoji_tone_medium,
        R.string.uise_emoji_tone_medium_dark,
        R.string.uise_emoji_tone_dark,
    )

/** Above the anchor and centred on it, below when there is no room above, and never outside the window. */
internal class UiseAbovePosition(private val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x = anchorBounds.center.x - popupContentSize.width / 2
        val above = anchorBounds.top - gap - popupContentSize.height
        return IntOffset(
            x = x.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
            y = if (above >= 0) above else anchorBounds.bottom + gap,
        )
    }
}

/** [UiseEmojiTones] above the emoji they belong to. */
@Composable
internal fun UiseEmojiTonePopup(
    emoji: UiseEmoji,
    onPick: (UiseEmoji) -> Unit,
    onDismiss: () -> Unit,
) {
    val gap = with(LocalDensity.current) { UiseTheme.spacing.xs.roundToPx() }
    Popup(
        popupPositionProvider = remember(gap) { UiseAbovePosition(gap) },
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        UiseEmojiTones(emoji, onPick)
    }
}

/** The emoji without a tone and in its five tones. A tone picked here is remembered by the state. */
@Composable
internal fun UiseEmojiTones(emoji: UiseEmoji, onPick: (UiseEmoji) -> Unit) {
    // A variant the device cannot draw was taken out of the list, so the names are found by the tone of the text.
    val variants = remember(emoji.base, emoji.tones) { listOf(emoji.base) + emoji.tones }
    Surface(
        shape = UiseTheme.shapes.largeShape,
        color = UiseTheme.colors.surfaceContainerLow,
        // The border sets it apart from the panel where a shadow does not show, as in a dark theme.
        border = BorderStroke(1.dp, UiseTheme.colors.outlineVariant),
        shadowElevation = 6.dp,
    ) {
        Row(modifier = Modifier.padding(UiseTheme.spacing.xs).testTag(UiseEmojiPickerDefaults.TonesTag)) {
            variants.forEach { variant ->
                val tone = TONE_MODIFIERS.indexOfFirst { it in variant }
                val name =
                    if (tone < 0) {
                        emoji.name
                    } else {
                        stringResource(R.string.uise_emoji_with_tone, emoji.name, stringResource(TONE_NAMES[tone]))
                    }
                val chosen = variant == emoji.text
                Box(
                    modifier =
                        Modifier
                            .size(UiseEmojiPickerDefaults.ToneCellSize)
                            .uiseChosen(chosen)
                            .clickable(role = Role.Button) { onPick(emoji.copy(text = variant)) }
                            .semantics {
                                contentDescription = name
                                selected = chosen
                            },
                    contentAlignment = Alignment.Center,
                ) {
                    UiseEmojiGlyph(variant, UiseEmojiPickerDefaults.EmojiSize)
                }
            }
        }
    }
}

/** The skin tone modifiers from light to dark, the order of [UiseEmoji.tones]. */
private val TONE_MODIFIERS = listOf("🏻", "🏼", "🏽", "🏾", "🏿")
