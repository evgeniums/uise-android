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

package com.decfile.uise.attach

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.decfile.uise.R as UiseR
import com.decfile.uise.theme.UiseTheme

/** What the attach sheet shows, without the sheet around it: with a camera, without one, and with messages. */
@Composable
internal fun UiseAttachSheetGallery() {
    Surface(color = UiseTheme.colors.background) {
        Column(Modifier.padding(UiseTheme.spacing.xs), verticalArrangement = Arrangement.spacedBy(UiseTheme.spacing.xs)) {
            Sheet(showCamera = true)
            Sheet(showCamera = false)
            Sheet(showCamera = true, message = UiseAttachMessage.TooMany(maxItems = 10, rejected = 12))
            Sheet(showCamera = true, message = UiseAttachMessage.CameraDenied(permanently = true))
            Sheet(showCamera = true, extras = listOf(UiseAttachExtra("Text formatting", UiseR.drawable.uise_ic_letter_case, {}, selected = true)))
        }
    }
}

@Composable
private fun Sheet(showCamera: Boolean, message: UiseAttachMessage? = null, extras: List<UiseAttachExtra> = emptyList()) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = UiseTheme.colors.surfaceContainerLow,
        shape = UiseTheme.shapes.extraLargeShape,
    ) {
        Column(Modifier.padding(top = UiseTheme.spacing.md)) {
            UiseAttachSheetContent(onPick = {}, showCamera = showCamera, message = message, onOpenSettings = {}, extras = extras)
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseAttachSheetGalleryPreview() {
    UiseTheme { UiseAttachSheetGallery() }
}
