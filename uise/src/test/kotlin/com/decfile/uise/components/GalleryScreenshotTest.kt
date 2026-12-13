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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Screenshots of a gallery: light and dark, system font scale 1.0 and 1.5, and once right to left.
 * The golden images are `src/test/snapshots/<name>_<variant>.png`.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xxhdpi")
abstract class GalleryScreenshotTest(private val name: String, private val gallery: @Composable () -> Unit) {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun lightFontScale100() = capture("light_100")

    @Test
    fun darkFontScale100() = capture("dark_100", dark = true)

    @Test
    fun lightFontScale150() = capture("light_150", fontScale = 1.5f)

    @Test
    fun darkFontScale150() = capture("dark_150", dark = true, fontScale = 1.5f)

    @Test
    fun rightToLeft() = capture("rtl_100", direction = LayoutDirection.Rtl)

    private fun capture(
        variant: String,
        dark: Boolean = false,
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
    ) {
        composeRule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(base.density, fontScale),
                LocalLayoutDirection provides direction,
            ) {
                UiseTheme(darkTheme = dark) { gallery() }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/${name}_$variant.png")
    }
}
