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

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Screenshots of the avatar gallery: light and dark, system font scale 1.0 and 1.5.
 *
 * `./gradlew :uise:recordRoborazziDebug` writes the golden images to `src/test/snapshots`,
 * `./gradlew :uise:verifyRoborazziDebug` fails when a screenshot differs from its golden image.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xxhdpi")
class UiseAvatarScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun lightFontScale100() = capture("light_100", dark = false, fontScale = 1f)

    @Test
    fun darkFontScale100() = capture("dark_100", dark = true, fontScale = 1f)

    @Test
    fun lightFontScale150() = capture("light_150", dark = false, fontScale = 1.5f)

    @Test
    fun darkFontScale150() = capture("dark_150", dark = true, fontScale = 1.5f)

    private fun capture(name: String, dark: Boolean, fontScale: Float) {
        composeRule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                UiseTheme(darkTheme = dark) { UiseAvatarGallery() }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/avatar_$name.png")
    }
}
