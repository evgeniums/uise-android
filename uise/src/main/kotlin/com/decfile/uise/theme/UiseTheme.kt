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

import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

private val LocalUiseColors = staticCompositionLocalOf { lightUiseColors() }
private val LocalUiseTypography = staticCompositionLocalOf { UiseTypography() }
private val LocalUiseShapes = staticCompositionLocalOf { UiseShapes() }
private val LocalUiseSpacing = staticCompositionLocalOf { UiseSpacing() }
private val LocalUiseMotion = staticCompositionLocalOf { UiseMotion() }

/**
 * Theme of uise. It provides the uise tokens (read them through the [UiseTheme] object) and sets up
 * a Material 3 `MaterialTheme` from the same tokens, so Material components look consistent with uise ones.
 *
 * @param darkTheme selects the default [colors]; ignored when [colors] is given explicitly.
 * @param dynamicColor take the Material roles from the wallpaper (Android 12+); the semantic roles
 *   and the avatar palette still come from [colors].
 */
@Composable
fun UiseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    colors: UiseColors = if (darkTheme) darkUiseColors() else lightUiseColors(),
    typography: UiseTypography = UiseTypography(),
    shapes: UiseShapes = UiseShapes(),
    spacing: UiseSpacing = UiseSpacing(),
    motion: UiseMotion = UiseMotion(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current

    val resolvedColors =
        if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val scheme = if (colors.isLight) dynamicLightColorScheme(context) else dynamicDarkColorScheme(context)
            colors.withMaterialRoles(scheme)
        } else {
            colors
        }

    val animationsAllowed = remember(context) { systemAnimationsEnabled(context) }
    val resolvedMotion = if (motion.enabled && !animationsAllowed) motion.copy(enabled = false) else motion

    CompositionLocalProvider(
        LocalUiseColors provides resolvedColors,
        LocalUiseTypography provides typography,
        LocalUiseShapes provides shapes,
        LocalUiseSpacing provides spacing,
        LocalUiseMotion provides resolvedMotion,
    ) {
        MaterialTheme(
            colorScheme = resolvedColors.toMaterial(),
            typography = typography.material,
            shapes = shapes.toMaterial(),
            content = content,
        )
    }
}

/** Access to the tokens of the closest [UiseTheme]. */
object UiseTheme {
    val colors: UiseColors
        @Composable @ReadOnlyComposable get() = LocalUiseColors.current

    val typography: UiseTypography
        @Composable @ReadOnlyComposable get() = LocalUiseTypography.current

    val shapes: UiseShapes
        @Composable @ReadOnlyComposable get() = LocalUiseShapes.current

    val spacing: UiseSpacing
        @Composable @ReadOnlyComposable get() = LocalUiseSpacing.current

    val motion: UiseMotion
        @Composable @ReadOnlyComposable get() = LocalUiseMotion.current
}

/** False when the user turned system animations off (developer option or accessibility setting). */
private fun systemAnimationsEnabled(context: Context): Boolean =
    try {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    } catch (_: Exception) {
        true
    }
