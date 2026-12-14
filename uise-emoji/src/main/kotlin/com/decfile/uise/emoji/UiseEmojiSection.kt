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

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.decfile.uise.R as UiseR

/** A section of the panel with its tab: the recently used emoji, then the categories of the catalog. */
internal enum class UiseEmojiSection(
    val category: UiseEmojiCategoryId?,
    @param:DrawableRes val icon: Int,
    @param:StringRes val title: Int,
) {
    Recent(null, UiseR.drawable.uise_ic_clock, R.string.uise_emoji_recent),
    Common(UiseEmojiCategoryId.Common, UiseR.drawable.uise_ic_star, R.string.uise_emoji_common),
    Smileys(UiseEmojiCategoryId.SmileysEmotion, UiseR.drawable.uise_ic_mood_smile, R.string.uise_emoji_smileys),
    People(UiseEmojiCategoryId.PeopleBody, UiseR.drawable.uise_ic_hand_stop, R.string.uise_emoji_people),
    Animals(UiseEmojiCategoryId.AnimalsNature, UiseR.drawable.uise_ic_paw, R.string.uise_emoji_animals),
    Food(UiseEmojiCategoryId.FoodDrink, UiseR.drawable.uise_ic_tools_kitchen_2, R.string.uise_emoji_food),
    Travel(UiseEmojiCategoryId.TravelPlaces, UiseR.drawable.uise_ic_plane, R.string.uise_emoji_travel),
    Activities(UiseEmojiCategoryId.Activities, UiseR.drawable.uise_ic_ball_football, R.string.uise_emoji_activities),
    Objects(UiseEmojiCategoryId.Objects, UiseR.drawable.uise_ic_bulb, R.string.uise_emoji_objects),
    Symbols(UiseEmojiCategoryId.Symbols, UiseR.drawable.uise_ic_heart, R.string.uise_emoji_symbols),
    Flags(UiseEmojiCategoryId.Flags, UiseR.drawable.uise_ic_flag, R.string.uise_emoji_flags),
}
