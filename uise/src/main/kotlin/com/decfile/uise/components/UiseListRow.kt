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

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseTheme

/** Defaults of [UiseListRow]. */
object UiseListRowDefaults {
    val OneLineHeight = 48.dp
    val TwoLineHeight = 60.dp
    const val DisabledAlpha = 0.38f
}

/**
 * A row of a list: [leading] content, a title with an optional [subtitle], [trailing] content.
 * Both texts stay on one line. The row grows with the system font scale.
 *
 * @param onClick and [onLongClick]: without either the row does not react to touches.
 * @param onLongClickLabel what the long press does, for screen readers.
 * @param titleColor overrides the colour of the title, for a row that is an action.
 * @param subtitleColor overrides the colour of the subtitle, for a line that warns.
 * @param titleNote a quieter text after the title on the same line, see [UiseTitleWithNote]; none when null or blank.
 */
@Composable
fun UiseListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    enabled: Boolean = true,
    titleColor: Color = Color.Unspecified,
    subtitleColor: Color = Color.Unspecified,
    titleNote: String? = null,
) {
    val spacing = UiseTheme.spacing
    val colors = UiseTheme.colors
    val type = UiseTheme.typography.material
    val clicks =
        if (onClick != null || onLongClick != null) {
            Modifier.combinedClickable(
                enabled = enabled,
                onClick = onClick ?: {},
                onLongClick = onLongClick,
                onLongClickLabel = onLongClickLabel,
            )
        } else {
            Modifier
        }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .then(clicks)
                .heightIn(
                    min =
                        if (subtitle != null) {
                            UiseListRowDefaults.TwoLineHeight
                        } else {
                            UiseListRowDefaults.OneLineHeight
                        },
                ).alpha(if (enabled) 1f else UiseListRowDefaults.DisabledAlpha)
                .padding(horizontal = spacing.lg, vertical = spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Column(modifier = Modifier.weight(1f)) {
            if (titleNote.isNullOrBlank()) {
                Text(
                    text = title,
                    style = type.bodyLarge.directedByContent(),
                    color = titleColor.takeOrElse { colors.onSurface },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                UiseTitleWithNote(
                    title = title,
                    note = titleNote,
                    style = type.bodyLarge,
                    titleColor = titleColor.takeOrElse { colors.onSurface },
                )
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = type.bodySmall.directedByContent(),
                    color = subtitleColor.takeOrElse { colors.onSurfaceVariant },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing?.invoke()
    }
}
