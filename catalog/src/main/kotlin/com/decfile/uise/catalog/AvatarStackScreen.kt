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

import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.decfile.uise.components.UiseAvatar
import com.decfile.uise.components.UiseAvatarStack
import com.decfile.uise.components.UiseAvatarStackDefaults

private val NAMES = listOf("Anna", "Bob", "Chen", "Dina", "Egor")

@Composable
internal fun AvatarStackScreen() {
    var avatars by rememberSaveable { mutableFloatStateOf(3f) }
    var count by rememberSaveable { mutableFloatStateOf(5f) }
    var taps by rememberSaveable { mutableIntStateOf(0) }

    CatalogScreen {
        UiseAvatarStack(
            avatars =
                NAMES.take(avatars.toInt()).map { name ->
                    { UiseAvatar(name = name, size = UiseAvatarStackDefaults.AvatarSize) }
                },
            count = count.toInt(),
            contentDescription = "Unread elsewhere: ${count.toInt()}",
            onClick = { taps++ },
        )
        Text("Tapped $taps times")
        SectionTitle("Avatars: ${avatars.toInt()}")
        Slider(value = avatars, onValueChange = { avatars = it }, valueRange = 0f..5f, steps = 4)
        SectionTitle("Count: ${count.toInt()}")
        Slider(value = count, onValueChange = { count = it }, valueRange = 0f..150f)
    }
}
