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

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.decfile.uise.qr.UiseQrScanner
import com.decfile.uise.qr.rememberUiseQrScannerState

private const val SHOWN_TEXT = 200
private const val SHOWN_BYTES = 16

@Composable
internal fun QrScannerScreen() {
    val state = rememberUiseQrScannerState()
    var result by rememberSaveable { mutableStateOf("Nothing scanned yet") }
    var count by rememberSaveable { mutableIntStateOf(0) }

    CatalogScreen {
        UiseQrScanner(
            onResult = { found ->
                count++
                result =
                    "${found.bytes.size} bytes: ${found.text.take(SHOWN_TEXT)}\n" +
                        found.bytes.take(SHOWN_BYTES).joinToString(" ") { "%02x".format(it) }
            },
            modifier = Modifier.fillMaxWidth().height(440.dp),
            state = state,
        )
        Text("Results: $count")
        Text(result)
        Button(onClick = state::resume, enabled = state.paused) { Text("Scan again") }
        SwitchRow("Camera on", state.active) { state.active = it }
    }
}
