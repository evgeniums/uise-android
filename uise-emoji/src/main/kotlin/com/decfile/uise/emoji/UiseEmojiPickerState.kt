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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/** How many recently used emoji are kept, as on the desktop. */
const val UISE_EMOJI_MAX_RECENT = 7

/**
 * What a picker remembers: the recently used emoji and the chosen skin tones. The app keeps it between runs as the
 * string of [toSnapshot] and gives it back with [fromSnapshot]. A composer and a reaction picker each have their own,
 * so that reacting does not reorder what one writes with.
 *
 * @param recent the recently used emoji without skin tones, the latest first.
 * @param variants the chosen variant of an emoji, by its base.
 */
@Stable
class UiseEmojiPickerState(
    recent: List<String> = emptyList(),
    variants: Map<String, String> = emptyMap(),
    val maxRecent: Int = UISE_EMOJI_MAX_RECENT,
) {
    var recent: List<String> by mutableStateOf(recent.distinct().take(maxRecent))
        private set

    var variants: Map<String, String> by mutableStateOf(variants)
        private set

    /** Notes that [emoji] was picked, in the tone of its text. A picker calls this itself. */
    fun pick(emoji: UiseEmoji) {
        recent = (listOf(emoji.base) + recent).distinct().take(maxRecent)
        if (emoji.tones.isNotEmpty()) {
            variants = if (emoji.text == emoji.base) variants - emoji.base else variants + (emoji.base to emoji.text)
        }
    }

    /** [emoji] in its chosen tone, or as it is when none was chosen or the chosen one cannot be drawn. */
    fun preferred(emoji: UiseEmoji): UiseEmoji {
        val variant = variants[emoji.base]
        return if (variant != null && variant in emoji.tones) emoji.copy(text = variant) else emoji
    }

    /** The state as a string to keep: the recent emoji on the first line, pairs of base and variant on the second. */
    fun toSnapshot(): String =
        recent.joinToString(" ") + "\n" + variants.entries.joinToString(" ") { "${it.key} ${it.value}" }

    companion object {
        /** The state of a [toSnapshot] string; an empty state for null. */
        fun fromSnapshot(snapshot: String?, maxRecent: Int = UISE_EMOJI_MAX_RECENT): UiseEmojiPickerState {
            val lines = snapshot.orEmpty().split('\n')
            fun words(line: Int) = lines.getOrNull(line).orEmpty().split(' ').filter { it.isNotEmpty() }
            val variants = words(1).chunked(2).filter { it.size == 2 }.associate { it[0] to it[1] }
            return UiseEmojiPickerState(words(0), variants, maxRecent)
        }

        internal fun saver(maxRecent: Int): Saver<UiseEmojiPickerState, String> =
            Saver(save = { it.toSnapshot() }, restore = { fromSnapshot(it, maxRecent) })
    }
}

/** A state that survives a recreation of the activity. [recent] and [variants] are what it starts with. */
@Composable
fun rememberUiseEmojiPickerState(
    recent: List<String> = emptyList(),
    variants: Map<String, String> = emptyMap(),
    maxRecent: Int = UISE_EMOJI_MAX_RECENT,
): UiseEmojiPickerState =
    rememberSaveable(saver = UiseEmojiPickerState.saver(maxRecent)) {
        UiseEmojiPickerState(recent, variants, maxRecent)
    }
