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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseTheme

private val ALPHABET = ('A'..'Z').map { it.toString() }

/** [UiseLetterIndex] with a few letters, the whole alphabet, too little height and none at all. */
@Composable
internal fun UiseLetterIndexGallery() {
    val spacing = UiseTheme.spacing
    Surface(color = UiseTheme.colors.surface) {
        Row(modifier = Modifier.padding(spacing.lg), horizontalArrangement = Arrangement.spacedBy(spacing.xl)) {
            UiseLetterIndex(letters = listOf("B", "J", "L", "M", "P", "S"), onSelect = {}, selected = "L")
            UiseLetterIndex(letters = ALPHABET, onSelect = {}, modifier = Modifier.height(640.dp))
            UiseLetterIndex(letters = ALPHABET, onSelect = {}, modifier = Modifier.height(240.dp))
            UiseLetterIndex(letters = listOf("А", "Б", "Я", "#", "😀"), onSelect = {})
            UiseLetterIndex(letters = emptyList(), onSelect = {})
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseLetterIndexGalleryPreview() {
    UiseTheme { UiseLetterIndexGallery() }
}
