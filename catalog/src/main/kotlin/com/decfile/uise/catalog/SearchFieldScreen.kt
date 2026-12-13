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

import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.decfile.uise.R
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.components.UiseSearchField

@Composable
internal fun SearchFieldScreen() {
    var value by rememberSaveable { mutableStateOf("") }
    var trailing by rememberSaveable { mutableStateOf(true) }
    var enabled by rememberSaveable { mutableStateOf(true) }
    var searched by rememberSaveable { mutableStateOf("") }

    CatalogScreen {
        UiseSearchField(
            value = value,
            onValueChange = { value = it },
            placeholder = "Search contacts",
            trailing =
                if (trailing) {
                    {
                        IconButton(onClick = {}) {
                            UiseIcon(R.drawable.uise_ic_user_plus, contentDescription = "Add")
                        }
                    }
                } else {
                    null
                },
            onSearch = { searched = value },
            enabled = enabled,
        )
        Text("Searched: $searched")
        SwitchRow("Trailing action", trailing) { trailing = it }
        SwitchRow("Enabled", enabled) { enabled = it }
    }
}
