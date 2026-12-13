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

package com.decfile.uise.qr

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseTheme

private const val LINK = "https://example.com/invite/4f9a2c7e1b"

/** [UiseQrCode]: sizes, error correction levels, quiet zones, the largest code and data that does not fit. */
@Composable
internal fun UiseQrCodeGallery() {
    val spacing = UiseTheme.spacing
    Surface(color = UiseTheme.colors.surface) {
        Column(modifier = Modifier.padding(spacing.lg), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.md), verticalAlignment = Alignment.Bottom) {
                Labelled("Text", 128.dp) { UiseQrCode("Hello, world") }
                Labelled("Small", 64.dp) { UiseQrCode("Hello, world") }
                Labelled("Too long", 120.dp) { UiseQrCode(ByteArray(UiseQrLimits.MAX_BYTES + 1)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                UiseQrEcc.entries.forEach { ecc -> Labelled(ecc.name, 76.dp) { UiseQrCode(LINK, ecc = ecc) } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                listOf(0, 2, 4).forEach { zone ->
                    Labelled("Quiet zone $zone", 96.dp) { UiseQrCode(LINK, quietZone = zone) }
                }
            }
            Labelled("${UiseQrLimits.MAX_BYTES} bytes, the most", 220.dp) {
                UiseQrCode(ByteArray(UiseQrLimits.MAX_BYTES) { (it * 31 + 7).toByte() })
            }
        }
    }
}

@Composable
private fun Labelled(label: String, width: Dp, content: @Composable () -> Unit) {
    Column(modifier = Modifier.width(width), horizontalAlignment = Alignment.CenterHorizontally) {
        content()
        Text(
            text = label,
            modifier = Modifier.fillMaxWidth(),
            style = UiseTheme.typography.material.labelSmall,
            color = UiseTheme.colors.onSurfaceVariant,
        )
    }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseQrCodeGalleryPreview() {
    UiseTheme { UiseQrCodeGallery() }
}
