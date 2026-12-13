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

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.decfile.uise.R
import com.decfile.uise.theme.UiseTheme

/** Defaults of [UiseCallBar]. */
object UiseCallBarDefaults {
    val MinHeight = 48.dp
}

/**
 * The bar of a running call, at the top of every screen. The whole bar is one button.
 *
 * @param duration already formatted by the caller.
 * @param actionLabel says what a tap does.
 * @param windowInsets space above the content that the bar's background still covers; pass an empty value when
 *   something else has already taken care of the status bar.
 */
@Composable
fun UiseCallBar(
    title: String,
    duration: String,
    actionLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets = WindowInsets.statusBars,
) {
    val spacing = UiseTheme.spacing
    val colors = UiseTheme.colors
    val style = UiseTheme.typography.material.titleSmall
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(colors.success)
                .clickable(role = Role.Button, onClick = onClick)
                .windowInsetsPadding(windowInsets)
                .heightIn(min = UiseCallBarDefaults.MinHeight)
                .padding(horizontal = spacing.lg, vertical = spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UiseIcon(R.drawable.uise_ic_phone, contentDescription = null, tint = colors.onSuccess)
        // The box takes the free width, so that the title stays at the start whatever its direction.
        Box(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = style.directedByContent(),
                color = colors.onSuccess,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(text = duration, style = style, color = colors.onSuccess, maxLines = 1)
        Text(text = actionLabel, style = style, color = colors.onSuccess, maxLines = 1)
    }
}
