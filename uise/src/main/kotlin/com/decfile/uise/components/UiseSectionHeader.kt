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

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.decfile.uise.theme.UiseTheme

/** The title of a section of a list, or the letter above a group of names. Marked as a heading. */
@Composable
fun UiseSectionHeader(text: String, modifier: Modifier = Modifier) {
    val spacing = UiseTheme.spacing
    Text(
        text = text,
        style = UiseTheme.typography.material.titleSmall.directedByContent(),
        fontWeight = FontWeight.Bold,
        color = UiseTheme.colors.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier =
            modifier
                .padding(start = spacing.lg, end = spacing.lg, top = spacing.sm, bottom = spacing.xxs)
                .semantics { heading() },
    )
}
