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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseTheme

/** Defaults of [UiseAvatarStack]. */
object UiseAvatarStackDefaults {
    val AvatarSize = 24.dp
    val MinTouchTarget = 48.dp

    /** How many avatars are drawn; the badge carries the rest. */
    const val MaxAvatars = 3

    /** Part of an avatar hidden under the next one. */
    const val Overlap = 0.4f
}

/**
 * A few overlapping avatars with a count, as one button.
 *
 * @param avatars content of the avatars, each drawn at [avatarSize]; only the first three are shown.
 * @param count shown in a badge on the last avatar; no badge for zero.
 * @param contentDescription the only thing read out for the whole stack.
 */
@Composable
fun UiseAvatarStack(
    avatars: List<@Composable () -> Unit>,
    count: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    avatarSize: Dp = UiseAvatarStackDefaults.AvatarSize,
    badgeColor: UiseBadgeColor = UiseBadgeColor.Attention,
) {
    val ring = UiseTheme.spacing.xxs
    Box(
        modifier =
            modifier
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { this.contentDescription = contentDescription }
                .sizeIn(
                    minWidth = UiseAvatarStackDefaults.MinTouchTarget,
                    minHeight = UiseAvatarStackDefaults.MinTouchTarget,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.clearAndSetSemantics {},
            // A negative space overlaps the items, and a Row mirrors them in right-to-left layouts.
            horizontalArrangement = Arrangement.spacedBy(-(avatarSize * UiseAvatarStackDefaults.Overlap)),
            verticalAlignment = Alignment.Top,
        ) {
            avatars.take(visibleAvatarCount(avatars.size)).forEach { avatar ->
                Box(
                    modifier =
                        Modifier
                            .size(avatarSize + ring * 2)
                            .background(UiseTheme.colors.surface, CircleShape)
                            .padding(ring)
                            .clip(CircleShape),
                ) {
                    avatar()
                }
            }
            UiseBadge(count = count, color = badgeColor)
        }
    }
}

internal fun visibleAvatarCount(avatars: Int): Int = avatars.coerceIn(0, UiseAvatarStackDefaults.MaxAvatars)
