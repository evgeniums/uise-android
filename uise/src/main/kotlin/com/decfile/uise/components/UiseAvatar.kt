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

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.decfile.uise.R
import com.decfile.uise.theme.UiseTheme

/** Presence shown as a dot on an avatar. */
enum class UiseAvatarStatus {
    Online,
    Away,
    Busy,
    Offline,
}

/**
 * Round avatar: the [image] if there is one, otherwise the initials of [name] on a background colour
 * chosen from the theme's avatar palette by the name (the same name always gets the same colour).
 *
 * The initials keep a constant size relative to the avatar and do not follow the system font scale:
 * they live inside a fixed circle, and scaling them would only clip them.
 *
 * @param status optional presence dot in the bottom end corner.
 * @param statusRingColor colour of the ring that separates the dot from the avatar; set it to the colour
 *   the avatar is drawn on (a list row on a different surface, for example).
 * @param contentDescription overrides the spoken description (default: the name and the status).
 */
@Composable
fun UiseAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    image: Painter? = null,
    status: UiseAvatarStatus? = null,
    statusRingColor: Color = UiseTheme.colors.surface,
    contentDescription: String? = null,
) {
    val colors = UiseTheme.colors
    val background = colors.avatarPalette[avatarColorIndex(name, colors.avatarPalette.size)]

    val description =
        contentDescription
            ?: if (status != null) {
                stringResource(R.string.uise_avatar_description_with_status, name, stringResource(status.textRes()))
            } else {
                name
            }

    Box(
        modifier =
            modifier
                .size(size)
                .semantics(mergeDescendants = true) { this.contentDescription = description },
    ) {
        Box(
            modifier = Modifier.matchParentSize().clip(CircleShape).background(background),
            contentAlignment = Alignment.Center,
        ) {
            if (image != null) {
                Image(
                    painter = image,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                val fontSize = with(LocalDensity.current) { (size * INITIALS_SIZE_RATIO).toSp() }
                Text(
                    text = avatarInitials(name),
                    color = colors.onAvatar,
                    fontSize = fontSize,
                    // The line box is exactly the glyph size: the default line height of the text style
                    // grows with the system font scale and would push the initials out of the centre.
                    lineHeight = fontSize,
                    style = TextStyle(lineHeightStyle = CENTERED_LINE),
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
        if (status != null) {
            val dot = (size * STATUS_DOT_RATIO).coerceAtLeast(MIN_STATUS_DOT)
            val ring = (dot * STATUS_RING_RATIO).coerceAtLeast(MIN_STATUS_RING)
            Box(
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = -(size * STATUS_INSET_RATIO), y = -(size * STATUS_INSET_RATIO))
                        .size(dot)
                        .background(statusRingColor, CircleShape)
                        .padding(ring)
                        .background(status.color(), CircleShape),
            )
        }
    }
}

private const val INITIALS_SIZE_RATIO = 0.38f
private val CENTERED_LINE = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)
private const val STATUS_DOT_RATIO = 0.3f
private const val STATUS_RING_RATIO = 0.18f
private const val STATUS_INSET_RATIO = 0.03f
private val MIN_STATUS_DOT = 10.dp
private val MIN_STATUS_RING = 2.dp

@Composable
private fun UiseAvatarStatus.color(): Color {
    val colors = UiseTheme.colors
    return when (this) {
        UiseAvatarStatus.Online -> colors.success
        UiseAvatarStatus.Away -> colors.warning
        UiseAvatarStatus.Busy -> colors.error
        UiseAvatarStatus.Offline -> colors.outline
    }
}

private fun UiseAvatarStatus.textRes(): Int =
    when (this) {
        UiseAvatarStatus.Online -> R.string.uise_status_online
        UiseAvatarStatus.Away -> R.string.uise_status_away
        UiseAvatarStatus.Busy -> R.string.uise_status_busy
        UiseAvatarStatus.Offline -> R.string.uise_status_offline
    }

/**
 * Up to two initials, upper-cased: those of the first and of the last word of [name].
 * A word is a whitespace-separated part of the name that has a letter or a digit, and its initial is the first letter
 * or digit in it: "(Alice) Bob" gives "AB", "One - Two" gives "OT". A name with no word at all ("-", an emoji) gives
 * its first symbol. "?" when the name is blank. Works on code points, so an emoji or a letter outside the BMP is not
 * cut in half.
 */
internal fun avatarInitials(name: String): String {
    val parts = name.trim().split(WHITESPACE).filter { it.isNotEmpty() }
    if (parts.isEmpty()) {
        return "?"
    }
    val initials = parts.mapNotNull { it.firstLetterOrDigit() }
    val result = when (initials.size) {
        0 -> parts.first().firstCodePoint()
        1 -> initials.first()
        else -> initials.first() + initials.last()
    }
    return result.uppercase()
}

/** Stable index into a palette of [size] colours for [name]; the case and the outer spaces of the name do not matter. */
internal fun avatarColorIndex(name: String, size: Int): Int = Math.floorMod(name.trim().lowercase().hashCode(), size)

private val WHITESPACE = Regex("\\s+")

private fun String.firstCodePoint(): String = String(Character.toChars(codePointAt(0)))

/** The first letter or digit of this string as a string, or null when it has none. */
private fun String.firstLetterOrDigit(): String? {
    var i = 0
    while (i < length) {
        val cp = codePointAt(i)
        if (Character.isLetterOrDigit(cp)) {
            return String(Character.toChars(cp))
        }
        i += Character.charCount(cp)
    }
    return null
}
