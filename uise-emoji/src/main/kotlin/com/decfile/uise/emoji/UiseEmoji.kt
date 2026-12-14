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

import androidx.compose.runtime.Immutable

/**
 * One emoji.
 *
 * @param text what to insert into a message or to send, in the chosen skin tone.
 * @param base the emoji without a skin tone; it identifies the emoji in the recently used list.
 * @param name the English name, lower case.
 * @param iconId the id of the emoji in the desktop icon pack, which names it in a reaction. Null for an emoji that
 * the pack does not have.
 * @param tones the five skin tone variants from light to dark, or empty.
 */
@Immutable
data class UiseEmoji(
    val text: String,
    val base: String,
    val name: String,
    val iconId: String? = null,
    val tones: List<String> = emptyList(),
)

/** Which emoji a picker offers. */
enum class UiseEmojiSet {
    /** Every emoji, with skin tones: what can be written into a text. */
    All,

    /** The emoji of the icon pack only, each with an icon id and without skin tones: what can be a reaction. */
    Reactions,
}

/** The sections of the picker, in their order. [Common] repeats emoji of the other sections. */
enum class UiseEmojiCategoryId(internal val key: String) {
    Common("common"),
    SmileysEmotion("smileys-emotion"),
    PeopleBody("people-body"),
    AnimalsNature("animals-nature"),
    FoodDrink("food-drink"),
    TravelPlaces("travel-places"),
    Activities("activities"),
    Objects("objects"),
    Symbols("symbols"),
    Flags("flags"),
}

@Immutable
data class UiseEmojiCategory(
    val id: UiseEmojiCategoryId,
    val emoji: List<UiseEmoji>,
)
