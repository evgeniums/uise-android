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
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** The default palettes must stay readable: WCAG AA for text (4.5:1), and 3:1 for the outline. */
class UiseColorsContrastTest {
    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        val lighter = maxOf(la, lb)
        val darker = minOf(la, lb)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun textPairs(c: UiseColors): List<Triple<String, Color, Color>> =
        listOf(
            Triple("primary", c.primary, c.onPrimary),
            Triple("primaryContainer", c.primaryContainer, c.onPrimaryContainer),
            Triple("secondary", c.secondary, c.onSecondary),
            Triple("secondaryContainer", c.secondaryContainer, c.onSecondaryContainer),
            Triple("tertiary", c.tertiary, c.onTertiary),
            Triple("tertiaryContainer", c.tertiaryContainer, c.onTertiaryContainer),
            Triple("error", c.error, c.onError),
            Triple("errorContainer", c.errorContainer, c.onErrorContainer),
            Triple("background", c.background, c.onBackground),
            Triple("surface", c.surface, c.onSurface),
            Triple("surfaceVariant", c.surfaceVariant, c.onSurfaceVariant),
            Triple("surfaceContainerHighest", c.surfaceContainerHighest, c.onSurface),
            Triple("inverseSurface", c.inverseSurface, c.inverseOnSurface),
            Triple("success", c.success, c.onSuccess),
            Triple("successContainer", c.successContainer, c.onSuccessContainer),
            Triple("warning", c.warning, c.onWarning),
            Triple("warningContainer", c.warningContainer, c.onWarningContainer),
        )

    private fun check(label: String, c: UiseColors) {
        textPairs(c).forEach { (name, background, foreground) ->
            val ratio = contrast(background, foreground)
            assertTrue("$label $name: contrast $ratio < 4.5", ratio >= 4.5)
        }
        c.avatarPalette.forEachIndexed { i, background ->
            val ratio = contrast(background, c.onAvatar)
            assertTrue("$label avatar[$i]: contrast $ratio < 4.5", ratio >= 4.5)
        }
        val outline = contrast(c.outline, c.surface)
        assertTrue("$label outline: contrast $outline < 3", outline >= 3.0)
    }

    @Test
    fun lightPaletteIsReadable() = check("light", lightUiseColors())

    @Test
    fun darkPaletteIsReadable() = check("dark", darkUiseColors())

    @Test
    fun lightAndDarkSelectTheMatchingMaterialScheme() {
        assertTrue(lightUiseColors().isLight)
        assertTrue(!darkUiseColors().isLight)
        assertTrue(lightUiseColors().toMaterial().background == lightUiseColors().background)
        assertTrue(darkUiseColors().toMaterial().background == darkUiseColors().background)
    }
}
