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

package com.decfile.uise.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.decfile.uise.R
import com.decfile.uise.theme.UiseTheme

private const val LONG_TEXT = "a very long search text that does not fit into the field at all"

/** [UiseSearchField] empty, filled, long, disabled and with trailing actions. */
@Composable
internal fun UiseSearchFieldGallery() {
    val spacing = UiseTheme.spacing
    Surface(color = UiseTheme.colors.surface) {
        Column(modifier = Modifier.padding(spacing.lg), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            UiseSearchField(value = "", onValueChange = {}, placeholder = "Search")
            UiseSearchField(value = "Anna", onValueChange = {}, placeholder = "Search")
            UiseSearchField(value = LONG_TEXT, onValueChange = {}, placeholder = "Search")
            UiseSearchField(value = "", onValueChange = {}, placeholder = LONG_TEXT)
            UiseSearchField(value = "", onValueChange = {}, placeholder = "Disabled", enabled = false)
            listOf("", "Anna").forEach { value ->
                UiseSearchField(
                    value = value,
                    onValueChange = {},
                    placeholder = "Search contacts",
                    trailing = {
                        IconButton(onClick = {}) {
                            UiseIcon(R.drawable.uise_ic_user_plus, contentDescription = "Add")
                        }
                        IconButton(onClick = {}) {
                            UiseIcon(R.drawable.uise_ic_dots_vertical, contentDescription = "More")
                        }
                    },
                )
            }
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseSearchFieldGalleryPreview() {
    UiseTheme { UiseSearchFieldGallery() }
}
