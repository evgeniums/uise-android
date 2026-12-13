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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.decfile.uise.components.UiseBadge
import com.decfile.uise.components.UiseBadgeColor
import com.decfile.uise.theme.UiseTheme

@Composable
internal fun BadgeScreen() {
    var count by rememberSaveable { mutableFloatStateOf(7f) }
    CatalogScreen {
        SectionTitle("Count: ${count.toInt()}")
        Slider(value = count, onValueChange = { count = it }, valueRange = 0f..12_000f)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.lg),
        ) {
            UiseBadgeColor.entries.forEach { UiseBadge(count = count.toInt(), color = it) }
        }
        SectionTitle(UiseBadgeColor.entries.joinToString { it.name })
    }
}
