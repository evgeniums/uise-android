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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.unit.dp
import com.decfile.uise.components.UiseAvatar
import com.decfile.uise.components.UiseAvatarStatus
import com.decfile.uise.theme.UiseTheme

@Composable
internal fun AvatarScreen() {
    val spacing = UiseTheme.spacing
    var name by rememberSaveable { mutableStateOf("Anna Petrova") }
    var size by rememberSaveable { mutableFloatStateOf(56f) }
    var status by rememberSaveable { mutableStateOf<UiseAvatarStatus?>(UiseAvatarStatus.Online) }
    var withImage by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            UiseAvatar(
                name = name,
                size = size.dp,
                status = status,
                image = if (withImage) ColorPainter(Color(0xFF6C7689)) else null,
            )
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        SectionTitle("Size: ${size.toInt()} dp")
        Slider(value = size, onValueChange = { size = it }, valueRange = 24f..96f)

        SectionTitle("Status")
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            FilterChip(selected = status == null, onClick = { status = null }, label = { Text("None") })
            UiseAvatarStatus.entries.forEach {
                FilterChip(selected = status == it, onClick = { status = it }, label = { Text(it.name) })
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Image")
            Switch(checked = withImage, onCheckedChange = { withImage = it })
        }

        SectionTitle("Colour is taken from the name")
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            listOf("Anna", "Bob", "Chen", "Dmitry", "Elena", "Farid", "Gita", "Hugo").forEach {
                UiseAvatar(name = it, size = 40.dp)
            }
        }
    }
}
