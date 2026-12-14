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

package com.decfile.uise.voice

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseTheme

/** A stand-in for the caller's field in the galleries. */
@Composable
internal fun RowScope.SampleComposerField(text: String? = null) {
    val colors = UiseTheme.colors
    Row(
        modifier =
            Modifier
                .weight(1f)
                .background(colors.surfaceContainerHigh, RoundedCornerShape(24.dp))
                .heightIn(min = 48.dp)
                .padding(horizontal = UiseTheme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text ?: "Message",
            style = UiseTheme.typography.material.bodyLarge,
            color = if (text == null) colors.onSurfaceVariant else colors.onSurface,
        )
    }
}
