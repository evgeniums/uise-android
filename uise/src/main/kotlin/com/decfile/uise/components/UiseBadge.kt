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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseTheme
import java.text.NumberFormat

/** Colour roles of a [UiseBadge]. */
enum class UiseBadgeColor {
    /** Something new to look at. */
    Primary,

    /** Counted, but quiet (a muted source): the grey of the outline, lighter than a count that is new. */
    Muted,

    /** Needs attention: an error. */
    Attention,

    /** A notice to act on (the amber of a warning), not a count of messages. */
    Notice,

    /** A second kind of count next to a primary one. */
    Tertiary,

    /** A mention: the colour of mentions in the text of a message, which beats [Muted] so that a mention in a muted source shows. */
    Mention,
}

/** Defaults of [UiseBadge]. */
object UiseBadgeDefaults {
    /** Height and least width; both grow with the system font scale. */
    val MinSize = 20.dp
    val HorizontalPadding = 6.dp
}

/**
 * A count in a pill, written by [uiseCountText]. Nothing is shown for a [count] of zero or less.
 *
 * @param contentDescription what the number counts ("3 unread messages"); without it only the exact number is read.
 */
@Composable
fun UiseBadge(
    count: Int,
    modifier: Modifier = Modifier,
    color: UiseBadgeColor = UiseBadgeColor.Primary,
    contentDescription: String? = null,
) {
    if (count <= 0) {
        return
    }
    val locale = LocalConfiguration.current.locales[0]
    val text = uiseCountText(count.toLong(), locale)
    val (background, content) = color.colors()
    // An abbreviated count is read as the number it stands for.
    val exact = NumberFormat.getIntegerInstance(locale).format(count)
    val description = contentDescription ?: exact.takeIf { it != text }
    val spoken =
        if (description != null) {
            Modifier.clearAndSetSemantics { this.contentDescription = description }
        } else {
            Modifier
        }
    Box(
        modifier =
            modifier
                .then(spoken)
                // A count is never cut: on an anchor narrower than the badge it reaches past the anchor's end.
                .wrapContentWidth(Alignment.Start, unbounded = true)
                .defaultMinSize(minWidth = UiseBadgeDefaults.MinSize, minHeight = UiseBadgeDefaults.MinSize)
                .background(background, CircleShape)
                .padding(horizontal = UiseBadgeDefaults.HorizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = content,
            style = UiseTheme.typography.material.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun UiseBadgeColor.colors(): Pair<Color, Color> {
    val colors = UiseTheme.colors
    return when (this) {
        UiseBadgeColor.Primary -> colors.primary to colors.onPrimary
        UiseBadgeColor.Muted -> colors.outline to colors.surface
        UiseBadgeColor.Attention -> colors.error to colors.onError
        UiseBadgeColor.Notice -> colors.warning to colors.onWarning
        UiseBadgeColor.Tertiary -> colors.tertiary to colors.onTertiary
        // The text of the light theme's mention is white on it, the dark theme's mention is a light purple with dark text.
        UiseBadgeColor.Mention -> colors.mention to if (colors.isLight) Color.White else Color(0xFF2B1650)
    }
}
