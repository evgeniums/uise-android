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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import com.decfile.uise.theme.UiseTheme

/**
 * A card that asks for something to be done: an [icon], a [title], an optional [body], and two actions. It is the amber of a
 * warning, as the notice badge ([UiseBadgeColor.Notice]) that counts it.
 * The texts wrap and are never cut, because a notice has to be read whole.
 */
@Composable
fun UiseNoticeCard(
    icon: Painter,
    title: String,
    body: String?,
    actionLabel: String,
    onAction: () -> Unit,
    dismissLabel: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = UiseTheme.spacing
    val colors = UiseTheme.colors
    val type = UiseTheme.typography.material
    val buttonColors = ButtonDefaults.textButtonColors(contentColor = colors.onWarningContainer)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = UiseTheme.shapes.mediumShape,
        color = colors.warningContainer,
        contentColor = colors.onWarningContainer,
    ) {
        Column(modifier = Modifier.padding(start = spacing.lg, top = spacing.md, end = spacing.sm)) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.md), verticalAlignment = Alignment.Top) {
                UiseIcon(icon, contentDescription = null)
                Column(modifier = Modifier.weight(1f).padding(end = spacing.sm)) {
                    Text(text = title, style = type.titleSmall, fontWeight = FontWeight.Bold)
                    if (body != null) {
                        Text(text = body, style = type.bodySmall)
                    }
                }
            }
            // The buttons move to a second line when the labels do not fit side by side.
            FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss, colors = buttonColors) { Text(dismissLabel) }
                TextButton(onClick = onAction, colors = buttonColors) {
                    Text(text = actionLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
