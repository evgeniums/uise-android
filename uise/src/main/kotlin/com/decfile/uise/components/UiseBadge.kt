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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.decfile.uise.R
import com.decfile.uise.theme.UiseTheme
import java.text.NumberFormat
import java.util.Locale

/** Colour roles of a [UiseBadge]. */
enum class UiseBadgeColor {
    /** Something new to look at. */
    Primary,

    /** Counted, but quiet (a muted source). */
    Muted,

    /** Needs attention. */
    Attention,

    /** A second kind of count next to a primary one. */
    Tertiary,
}

/** Defaults of [UiseBadge]. */
object UiseBadgeDefaults {
    /** Height and least width; both grow with the system font scale. */
    val MinSize = 20.dp
    val HorizontalPadding = 6.dp

    /** Counts above this are shown as "99+". */
    const val MaxCount = 99
}

/**
 * A count in a pill. Nothing is shown for a [count] of zero or less.
 *
 * @param contentDescription what the number counts ("3 unread messages"); without it only the number is read.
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
    val text = badgeText(count, LocalConfiguration.current.locales[0], stringResource(R.string.uise_badge_overflow))
    val (background, content) = color.colors()
    val spoken =
        if (contentDescription != null) {
            Modifier.clearAndSetSemantics { this.contentDescription = contentDescription }
        } else {
            Modifier
        }
    Box(
        modifier =
            modifier
                .then(spoken)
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
        UiseBadgeColor.Muted -> colors.onSurfaceVariant to colors.surface
        UiseBadgeColor.Attention -> colors.error to colors.onError
        UiseBadgeColor.Tertiary -> colors.tertiary to colors.onTertiary
    }
}

/**
 * The number as [locale] writes it. Above [UiseBadgeDefaults.MaxCount] it is that maximum put into
 * [overflowFormat] (`%1$s+`).
 */
internal fun badgeText(count: Int, locale: Locale, overflowFormat: String): String {
    val number = NumberFormat.getIntegerInstance(locale)
    return if (count > UiseBadgeDefaults.MaxCount) {
        String.format(locale, overflowFormat, number.format(UiseBadgeDefaults.MaxCount))
    } else {
        number.format(count)
    }
}
