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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.components.UiseSearchField
import com.decfile.uise.components.uiseIconEntries
import com.decfile.uise.theme.UiseTheme

@Composable
internal fun IconsScreen() {
    val spacing = UiseTheme.spacing
    var filter by rememberSaveable { mutableStateOf("") }
    val icons = uiseIconEntries.filter { it.name.contains(filter.trim(), ignoreCase = true) }

    Column(
        modifier = Modifier.padding(spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        UiseSearchField(value = filter, onValueChange = { filter = it }, placeholder = "Filter by name")
        SectionTitle("${icons.size} of ${uiseIconEntries.size}")
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 88.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            items(icons, key = { it.id }) { icon ->
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    UiseIcon(icon.id, contentDescription = null)
                    Text(
                        text = if (icon.filled) "${icon.name} (filled)" else icon.name,
                        style = UiseTheme.typography.material.labelSmall,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
