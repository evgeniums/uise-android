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

/** The recent emoji first, then the basic ones, each once, at most [max] in all. */
internal fun uiseLeading(recent: List<UiseEmoji>, basics: List<UiseEmoji>, max: Int): List<UiseEmoji> =
    (recent + basics).distinctBy { it.base }.take(max.coerceAtLeast(0))

/**
 * The emoji of a reaction bar: the recently used reactions first, then the basic ones.
 *
 * @param recentIconIds icon ids of the reactions used before, the latest first; unknown ids are left out.
 */
fun uiseQuickReactions(
    recentIconIds: List<String>,
    catalog: UiseEmojiCatalog,
    max: Int = UISE_EMOJI_MAX_RECENT,
): List<UiseEmoji> = uiseLeading(recentIconIds.mapNotNull(catalog::byIconId), catalog.defaultReactions, max)

/**
 * The emoji of a reaction bar from the recently used reactions that a picker of [UiseEmojiSet.Reactions] keeps in [state] (the same state the picker
 * of the app shows, so that a reaction picked in either place leads the other), then the basic ones.
 */
fun uiseQuickReactions(
    state: UiseEmojiPickerState,
    catalog: UiseEmojiCatalog,
    max: Int = UISE_EMOJI_MAX_RECENT,
): List<UiseEmoji> =
    uiseLeading(state.recent.mapNotNull { catalog.find(it, UiseEmojiSet.Reactions) }, catalog.defaultReactions, max)
