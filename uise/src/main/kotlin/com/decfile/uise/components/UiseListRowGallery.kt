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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.decfile.uise.R
import com.decfile.uise.theme.UiseTheme

private const val LONG_TEXT = "A very long name that cannot possibly fit on one line of a narrow phone screen"

/** [UiseListRow] and [UiseSectionHeader] in every combination of slots, with long and disabled rows. */
@Composable
internal fun UiseListRowGallery() {
    Surface(color = UiseTheme.colors.surface) {
        Column(modifier = Modifier.padding(vertical = UiseTheme.spacing.sm)) {
            UiseSectionHeader("Section")
            UiseListRow(title = "Title only", onClick = {})
            UiseListRow(title = "Title and subtitle", subtitle = "Second line", onClick = {})
            UiseListRow(
                title = "With an icon",
                leading = { UiseIcon(R.drawable.uise_ic_devices_2, contentDescription = null) },
                trailing = { UiseBadge(count = 3, color = UiseBadgeColor.Attention) },
                onClick = {},
            )
            UiseListRow(
                title = "Anna Petrova",
                subtitle = "@anna",
                leading = { UiseAvatar(name = "Anna Petrova") },
                trailing = { UiseIcon(R.drawable.uise_ic_chevron_right, contentDescription = null) },
                onClick = {},
            )
            UiseListRow(
                title = LONG_TEXT,
                subtitle = LONG_TEXT,
                leading = { UiseAvatar(name = "Long") },
                trailing = { UiseBadge(count = 250) },
                onClick = {},
            )
            UiseListRow(
                title = "Alex Rivera",
                titleNote = "For work",
                subtitle = "@alex",
                leading = { UiseAvatar(name = "Alex Rivera") },
                onClick = {},
            )
            UiseListRow(
                title = LONG_TEXT,
                titleNote = LONG_TEXT,
                leading = { UiseAvatar(name = "Long") },
                trailing = { UiseBadge(count = 3) },
                onClick = {},
            )
            UiseListRow(title = "مريم الخطيب", subtitle = "متصلة الآن", leading = { UiseAvatar(name = "مريم") })
            UiseListRow(title = "A switch", trailing = { Switch(checked = true, onCheckedChange = null) })
            UiseListRow(
                title = "An action",
                titleColor = UiseTheme.colors.primary,
                leading = {
                    UiseIcon(R.drawable.uise_ic_plus, contentDescription = null, tint = UiseTheme.colors.primary)
                },
                onClick = {},
            )
            UiseListRow(title = "Disabled", subtitle = "Cannot be used now", enabled = false, onClick = {})
            HorizontalDivider(color = UiseTheme.colors.outlineVariant)
            UiseSectionHeader(LONG_TEXT)
            UiseListRow(title = "")
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseListRowGalleryPreview() {
    UiseTheme { UiseListRowGallery() }
}
