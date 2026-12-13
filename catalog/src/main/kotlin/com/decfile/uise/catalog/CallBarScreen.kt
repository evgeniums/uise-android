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

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.decfile.uise.components.UiseCallBar
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
internal fun CallBarScreen() {
    var seconds by rememberSaveable { mutableIntStateOf(135) }
    var taps by rememberSaveable { mutableIntStateOf(0) }
    var long by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            seconds++
        }
    }

    CatalogScreen {
        // The catalog already keeps clear of the status bar.
        UiseCallBar(
            title = if (long) LONG_TEXT else "Maria Keller",
            duration = String.format(Locale.getDefault(), "%02d:%02d", seconds / 60, seconds % 60),
            actionLabel = "Return",
            onClick = { taps++ },
            windowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp),
        )
        Text("Tapped $taps times")
        SwitchRow("Long title", long) { long = it }
    }
}
