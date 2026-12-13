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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.decfile.uise.qr.UiseQrCode
import com.decfile.uise.qr.UiseQrCodeDefaults
import com.decfile.uise.qr.UiseQrEcc
import com.decfile.uise.qr.UiseQrLimits
import com.decfile.uise.theme.UiseTheme
import kotlin.math.roundToInt

private const val MAX_QUIET_ZONE = 8

@Composable
internal fun QrCodeScreen() {
    var text by rememberSaveable { mutableStateOf("https://example.com/invite/4f9a2c7e1b") }
    var ecc by rememberSaveable { mutableStateOf(UiseQrEcc.Medium) }
    var quietZone by rememberSaveable { mutableIntStateOf(UiseQrCodeDefaults.QUIET_ZONE) }
    // Repeats the text, to try long data without typing it.
    var repeat by rememberSaveable { mutableIntStateOf(1) }

    CatalogScreen {
        val content = text.repeat(repeat)
        UiseQrCode(content, Modifier.fillMaxWidth(), ecc = ecc, quietZone = quietZone)
        Text("${content.encodeToByteArray().size} / ${UiseQrLimits.maxBytes(ecc)} bytes")
        OutlinedTextField(value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm)) {
            UiseQrEcc.entries.forEach { level ->
                FilterChip(selected = level == ecc, onClick = { ecc = level }, label = { Text(level.name) })
            }
        }
        Text("Quiet zone: $quietZone")
        Slider(
            value = quietZone.toFloat(),
            onValueChange = { quietZone = it.roundToInt() },
            valueRange = 0f..MAX_QUIET_ZONE.toFloat(),
            steps = MAX_QUIET_ZONE - 1,
        )
        Text("Text repeated $repeat times")
        Slider(value = repeat.toFloat(), onValueChange = { repeat = it.roundToInt() }, valueRange = 1f..80f)
    }
}
