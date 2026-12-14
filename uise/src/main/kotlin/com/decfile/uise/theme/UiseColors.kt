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

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Colour tokens of uise.
 *
 * The first part mirrors the Material 3 colour roles, so that any `MaterialTheme` component picks them up.
 * The second part holds the roles Material does not have but a messenger needs: semantic colours
 * (success, warning), the palette for generated avatars and the colours of chat message bubbles.
 * The bubble colours have defaults that follow [isLight], so a brand sets only the ones it wants to change.
 *
 * A brand is a value of this class: start from [lightUiseColors] / [darkUiseColors] and `copy(...)`
 * what differs, or build it from scratch.
 */
@Immutable
data class UiseColors(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val outline: Color,
    val outlineVariant: Color,
    val inverseSurface: Color,
    val inverseOnSurface: Color,
    val inversePrimary: Color,
    val scrim: Color,
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    /** Background colours for generated avatars. Every entry must reach 4.5:1 contrast with [onAvatar]. */
    val avatarPalette: List<Color>,
    val onAvatar: Color,
    /** Selects between the light and the dark Material colour scheme. */
    val isLight: Boolean,
    /** Background behind the messages of a chat. */
    val chatBackground: Color = bubbleDefaults(isLight).chatBackground,
    /** Background of a received message bubble. */
    val bubbleIncoming: Color = bubbleDefaults(isLight).bubbleIncoming,
    /** Background of an own message bubble. */
    val bubbleOutgoing: Color = bubbleDefaults(isLight).bubbleOutgoing,
    /** Background of a selected message bubble. */
    val bubbleSelected: Color = bubbleDefaults(isLight).bubbleSelected,
    /** Text in a bubble. */
    val onBubble: Color = bubbleDefaults(isLight).onBubble,
    /** Secondary text in a bubble: the text of a reply, file information, captions of a state. */
    val onBubbleVariant: Color = bubbleDefaults(isLight).onBubbleVariant,
    /** Time and status row of a received bubble. */
    val bubbleTimeIncoming: Color = bubbleDefaults(isLight).bubbleTimeIncoming,
    /** Time and status row of an own bubble. */
    val bubbleTimeOutgoing: Color = bubbleDefaults(isLight).bubbleTimeOutgoing,
    /** Reply bar and title, forward header, own reaction. */
    val bubbleAccent: Color = bubbleDefaults(isLight).bubbleAccent,
    /** Translucent tint of a block inside a received bubble: a reply, a forward comment, a reaction chip. */
    val bubbleTint: Color = bubbleDefaults(isLight).bubbleTint,
    /** The same tint inside an own bubble, and inside a selected one. */
    val bubbleTintOutgoing: Color = bubbleDefaults(isLight).bubbleTintOutgoing,
    /** The read ticks of an own message. */
    val statusRead: Color = bubbleDefaults(isLight).statusRead,
    /** Links in message text. */
    val link: Color = bubbleDefaults(isLight).link,
    /** Mentions in message text. */
    val mention: Color = bubbleDefaults(isLight).mention,
    /** Translucent background of the pills on the chat background: day, unread line, info lines. */
    val chatPill: Color = bubbleDefaults(isLight).chatPill,
    /** Colours for the names of senders in group chats, readable on [bubbleIncoming]. */
    val senderPalette: List<Color> = bubbleDefaults(isLight).senderPalette,
) {
    init {
        require(avatarPalette.isNotEmpty()) { "avatarPalette must not be empty" }
        require(senderPalette.isNotEmpty()) { "senderPalette must not be empty" }
    }
}

/** The Material 3 colour scheme that corresponds to these tokens. */
fun UiseColors.toMaterial(): ColorScheme =
    if (isLight) {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            inversePrimary = inversePrimary,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            inverseSurface = inverseSurface,
            inverseOnSurface = inverseOnSurface,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            outline = outline,
            outlineVariant = outlineVariant,
            scrim = scrim,
            surfaceContainerLowest = surfaceContainerLowest,
            surfaceContainerLow = surfaceContainerLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = surfaceContainerHighest,
        )
    } else {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            inversePrimary = inversePrimary,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            inverseSurface = inverseSurface,
            inverseOnSurface = inverseOnSurface,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            outline = outline,
            outlineVariant = outlineVariant,
            scrim = scrim,
            surfaceContainerLowest = surfaceContainerLowest,
            surfaceContainerLow = surfaceContainerLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = surfaceContainerHighest,
        )
    }

/**
 * Replaces the Material roles of these tokens with the roles of [scheme] (used for dynamic colour);
 * the semantic roles, the avatar palette and the bubble colours stay as they are.
 */
fun UiseColors.withMaterialRoles(scheme: ColorScheme): UiseColors =
    copy(
        primary = scheme.primary,
        onPrimary = scheme.onPrimary,
        primaryContainer = scheme.primaryContainer,
        onPrimaryContainer = scheme.onPrimaryContainer,
        secondary = scheme.secondary,
        onSecondary = scheme.onSecondary,
        secondaryContainer = scheme.secondaryContainer,
        onSecondaryContainer = scheme.onSecondaryContainer,
        tertiary = scheme.tertiary,
        onTertiary = scheme.onTertiary,
        tertiaryContainer = scheme.tertiaryContainer,
        onTertiaryContainer = scheme.onTertiaryContainer,
        error = scheme.error,
        onError = scheme.onError,
        errorContainer = scheme.errorContainer,
        onErrorContainer = scheme.onErrorContainer,
        background = scheme.background,
        onBackground = scheme.onBackground,
        surface = scheme.surface,
        onSurface = scheme.onSurface,
        surfaceVariant = scheme.surfaceVariant,
        onSurfaceVariant = scheme.onSurfaceVariant,
        surfaceContainerLowest = scheme.surfaceContainerLowest,
        surfaceContainerLow = scheme.surfaceContainerLow,
        surfaceContainer = scheme.surfaceContainer,
        surfaceContainerHigh = scheme.surfaceContainerHigh,
        surfaceContainerHighest = scheme.surfaceContainerHighest,
        outline = scheme.outline,
        outlineVariant = scheme.outlineVariant,
        inverseSurface = scheme.inverseSurface,
        inverseOnSurface = scheme.inverseOnSurface,
        inversePrimary = scheme.inversePrimary,
        scrim = scheme.scrim,
    )
