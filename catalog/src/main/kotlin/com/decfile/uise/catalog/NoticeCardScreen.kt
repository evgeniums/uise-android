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

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import com.decfile.uise.R
import com.decfile.uise.components.UiseNoticeCard

@Composable
internal fun NoticeCardScreen() {
    var shown by rememberSaveable { mutableStateOf(true) }
    var body by rememberSaveable { mutableStateOf(true) }
    var long by rememberSaveable { mutableStateOf(false) }
    var last by rememberSaveable { mutableStateOf("Nothing chosen") }

    CatalogScreen {
        if (shown) {
            UiseNoticeCard(
                icon = painterResource(R.drawable.uise_ic_key),
                title = if (long) LONG_TEXT else "Remember your passphrase?",
                body = if (!body) null else if (long) "$LONG_TEXT. $LONG_TEXT." else "Check it now.",
                actionLabel = if (long) "A rather long action label" else "Check",
                onAction = { last = "Action" },
                dismissLabel = if (long) "Remind me some other time" else "Later",
                onDismiss = {
                    last = "Dismissed"
                    shown = false
                },
            )
        } else {
            Button(onClick = { shown = true }) { Text("Show the card again") }
        }
        Text(last)
        SwitchRow("Body", body) { body = it }
        SwitchRow("Long text", long) { long = it }
    }
}
