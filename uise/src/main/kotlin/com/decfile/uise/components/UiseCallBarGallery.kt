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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseTheme

/** [UiseCallBar] with a short and a long title, and under a status bar. */
@Composable
internal fun UiseCallBarGallery() {
    val none = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp)
    Surface(color = UiseTheme.colors.surface) {
        Column(
            modifier = Modifier.padding(vertical = UiseTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(UiseTheme.spacing.md),
        ) {
            UiseCallBar("Maria Keller", "02:15", "Return", onClick = {}, windowInsets = none)
            UiseCallBar(
                "A very long name of the person or group on the other end",
                "1:02:15",
                "Return",
                onClick = {},
                windowInsets = none,
            )
            UiseCallBar("", "00:00", "Return", onClick = {}, windowInsets = none)
            UiseCallBar("Under a status bar", "02:15", "Return", onClick = {}, windowInsets = WindowInsets(top = 32.dp))
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseCallBarGalleryPreview() {
    UiseTheme { UiseCallBarGallery() }
}
