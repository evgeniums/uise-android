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

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.decfile.uise.R
import com.decfile.uise.components.UiseAvatar
import com.decfile.uise.components.UiseBadge
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.components.UiseListRow
import com.decfile.uise.components.UiseSectionHeader

@Composable
internal fun ListRowScreen() {
    var subtitle by rememberSaveable { mutableStateOf(true) }
    var leading by rememberSaveable { mutableStateOf(true) }
    var trailing by rememberSaveable { mutableStateOf(true) }
    var long by rememberSaveable { mutableStateOf(false) }
    var enabled by rememberSaveable { mutableStateOf(true) }
    var last by rememberSaveable { mutableStateOf("Not touched") }

    CatalogScreen {
        UiseSectionHeader(if (long) LONG_TEXT else "Section")
        UiseListRow(
            title = if (long) LONG_TEXT else "Anna Petrova",
            subtitle = if (!subtitle) null else if (long) LONG_TEXT else "@anna",
            leading = if (leading) ({ UiseAvatar(name = "Anna Petrova") }) else null,
            trailing = if (trailing) ({ UiseBadge(count = 3) }) else null,
            onClick = { last = "Clicked" },
            onLongClick = { last = "Long-clicked" },
            onLongClickLabel = "Show the menu",
            enabled = enabled,
        )
        UiseListRow(
            title = "A row without a subtitle",
            leading = if (leading) ({ UiseIcon(R.drawable.uise_ic_settings, null) }) else null,
            onClick = { last = "Second row clicked" },
        )
        Text(last)
        SwitchRow("Subtitle", subtitle) { subtitle = it }
        SwitchRow("Leading", leading) { leading = it }
        SwitchRow("Trailing", trailing) { trailing = it }
        SwitchRow("Long text", long) { long = it }
        SwitchRow("Enabled", enabled) { enabled = it }
    }
}
