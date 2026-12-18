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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.decfile.uise.components.UiseTypingIndicator
import com.decfile.uise.theme.UiseTheme

@Composable
internal fun TypingIndicatorScreen() {
    var text by rememberSaveable { mutableStateOf("Anna is typing") }
    val colors = UiseTheme.colors
    val type = UiseTheme.typography.material
    CatalogScreen {
        OutlinedTextField(value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth())
        SectionTitle("Body, primary")
        UiseTypingIndicator(text, type.bodyMedium, colors.primary, maxLines = 2)
        SectionTitle("Small, grey")
        UiseTypingIndicator(text, type.bodySmall, colors.onSurfaceVariant)
    }
}
