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

package com.decfile.uise.theme

import androidx.compose.ui.graphics.Color

/*
 * The default (neutral) palette of uise. It is a starting point, not a brand: every pair of "on" and
 * background colours below reaches at least 4.5:1 contrast (checked by UiseColorsContrastTest).
 */

/** Avatar backgrounds; all of them have at least 4.5:1 contrast with white text. */
internal val UiseAvatarPalette: List<Color> =
    listOf(
        Color(0xFFB3261E),
        Color(0xFFA3470F),
        Color(0xFF7A5A00),
        Color(0xFF2E6B2E),
        Color(0xFF00696B),
        Color(0xFF1F5FA8),
        Color(0xFF5B4BB5),
        Color(0xFF9B3E88),
    )

/** The default colours of chat message bubbles of one theme. */
internal class UiseBubbleDefaults(
    val chatBackground: Color,
    val bubbleIncoming: Color,
    val bubbleOutgoing: Color,
    val bubbleSelected: Color,
    val onBubble: Color,
    val onBubbleVariant: Color,
    val bubbleTimeIncoming: Color,
    val bubbleTimeOutgoing: Color,
    val bubbleAccent: Color,
    val bubbleTint: Color,
    val bubbleTintOutgoing: Color,
    val statusRead: Color,
    val link: Color,
    val mention: Color,
    val chatPill: Color,
    val senderPalette: List<Color>,
)

private val LightBubbles =
    UiseBubbleDefaults(
        chatBackground = Color(0xFFCBDCE6),
        bubbleIncoming = Color(0xFFFFFFFF),
        bubbleOutgoing = Color(0xFFDDF1FF),
        bubbleSelected = Color(0xFFAEE2FF),
        onBubble = Color(0xFF131416),
        onBubbleVariant = Color(0xFF41464F),
        bubbleTimeIncoming = Color(0xFF5A5F6E),
        bubbleTimeOutgoing = Color(0xFF41607C),
        bubbleAccent = Color(0xFF2B648F),
        bubbleTint = Color(0x0D000000),
        bubbleTintOutgoing = Color(0x8CFFFFFF),
        statusRead = Color(0xFF1565C0),
        link = Color(0xFF0F5CBA),
        mention = Color(0xFF7A3FBF),
        chatPill = Color(0xD9FFFFFF),
        senderPalette =
            listOf(
                Color(0xFFAA362D),
                Color(0xFF924C10),
                Color(0xFF2B6C1F),
                Color(0xFF7F3DBA),
                Color(0xFF17677D),
                Color(0xFF2D5FA2),
                Color(0xFFA1376B),
                Color(0xFF7D5813),
            ),
    )

private val DarkBubbles =
    UiseBubbleDefaults(
        chatBackground = Color(0xFF1B1D21),
        bubbleIncoming = Color(0xFF2D323B),
        bubbleOutgoing = Color(0xFF2F4E69),
        bubbleSelected = Color(0xFF1B3A72),
        onBubble = Color(0xFFE9EAEC),
        onBubbleVariant = Color(0xFFC6CAD2),
        bubbleTimeIncoming = Color(0xFFA8AFBB),
        bubbleTimeOutgoing = Color(0xFFB4D3EC),
        bubbleAccent = Color(0xFF8CC0EC),
        bubbleTint = Color(0x14FFFFFF),
        bubbleTintOutgoing = Color(0x33000000),
        statusRead = Color(0xFF8FC4FF),
        link = Color(0xFFA9CDF7),
        mention = Color(0xFFE0C8FB),
        chatPill = Color(0x1AFFFFFF),
        senderPalette =
            listOf(
                Color(0xFFFF8E86),
                Color(0xFFFFA357),
                Color(0xFF8CDB6F),
                Color(0xFFC9A2F5),
                Color(0xFF6FCCE8),
                Color(0xFF82B1FF),
                Color(0xFFF28CC0),
                Color(0xFFE3BE5C),
            ),
    )

internal fun bubbleDefaults(isLight: Boolean): UiseBubbleDefaults = if (isLight) LightBubbles else DarkBubbles

/** Default light colour tokens. */
fun lightUiseColors(): UiseColors =
    UiseColors(
        primary = Color(0xFF254D9D),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD6E0F5),
        onPrimaryContainer = Color(0xFF081021),
        secondary = Color(0xFF4F5C72),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE1E4EA),
        onSecondaryContainer = Color(0xFF111318),
        tertiary = Color(0xFF2F6F62),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFDBF0EC),
        onTertiaryContainer = Color(0xFF0C1D19),
        error = Color(0xFFB3261E),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
        background = Color(0xFFFAFAFA),
        onBackground = Color(0xFF131416),
        surface = Color(0xFFFAFAFA),
        onSurface = Color(0xFF131416),
        surfaceVariant = Color(0xFFE2E4E9),
        onSurfaceVariant = Color(0xFF363B45),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF1F2F3),
        surfaceContainer = Color(0xFFEDEEEF),
        surfaceContainerHigh = Color(0xFFE8E9EB),
        surfaceContainerHighest = Color(0xFFE3E4E6),
        outline = Color(0xFF6C7689),
        outlineVariant = Color(0xFFC6CAD2),
        inverseSurface = Color(0xFF26282B),
        inverseOnSurface = Color(0xFFF1F2F3),
        inversePrimary = Color(0xFFACC1EC),
        scrim = Color(0xFF000000),
        success = Color(0xFF1B6B3A),
        onSuccess = Color(0xFFFFFFFF),
        successContainer = Color(0xFFC4EFD0),
        onSuccessContainer = Color(0xFF00210F),
        warning = Color(0xFF8A5100),
        onWarning = Color(0xFFFFFFFF),
        warningContainer = Color(0xFFFFDDB8),
        onWarningContainer = Color(0xFF2C1700),
        avatarPalette = UiseAvatarPalette,
        onAvatar = Color.White,
        isLight = true,
    )

/** Default dark colour tokens. */
fun darkUiseColors(): UiseColors =
    UiseColors(
        primary = Color(0xFFACC1EC),
        onPrimary = Color(0xFF102042),
        primaryContainer = Color(0xFF173163),
        onPrimaryContainer = Color(0xFFD6E0F5),
        secondary = Color(0xFFC3CAD5),
        onSecondary = Color(0xFF212730),
        secondaryContainer = Color(0xFF323A48),
        onSecondaryContainer = Color(0xFFE1E4EA),
        tertiary = Color(0xFFB8E0D8),
        onTertiary = Color(0xFF183933),
        tertiaryContainer = Color(0xFF25564C),
        onTertiaryContainer = Color(0xFFDBF0EC),
        error = Color(0xFFF2B8B5),
        onError = Color(0xFF601410),
        errorContainer = Color(0xFF8C1D18),
        onErrorContainer = Color(0xFFF9DEDC),
        background = Color(0xFF111113),
        onBackground = Color(0xFFE4E5E7),
        surface = Color(0xFF111113),
        onSurface = Color(0xFFE4E5E7),
        surfaceVariant = Color(0xFF363B45),
        onSurfaceVariant = Color(0xFFC6CAD2),
        surfaceContainerLowest = Color(0xFF0C0C0E),
        surfaceContainerLow = Color(0xFF18191B),
        surfaceContainer = Color(0xFF1D1E20),
        surfaceContainerHigh = Color(0xFF26282B),
        surfaceContainerHighest = Color(0xFF303236),
        outline = Color(0xFF8790A1),
        outlineVariant = Color(0xFF363B45),
        inverseSurface = Color(0xFFE4E5E7),
        inverseOnSurface = Color(0xFF26282B),
        inversePrimary = Color(0xFF254D9D),
        scrim = Color(0xFF000000),
        success = Color(0xFF7DDA97),
        onSuccess = Color(0xFF00391B),
        successContainer = Color(0xFF00522A),
        onSuccessContainer = Color(0xFFC4EFD0),
        warning = Color(0xFFFFB867),
        onWarning = Color(0xFF4A2A00),
        warningContainer = Color(0xFF6A3C00),
        onWarningContainer = Color(0xFFFFDDB8),
        avatarPalette = UiseAvatarPalette,
        onAvatar = Color.White,
        isLight = false,
    )
