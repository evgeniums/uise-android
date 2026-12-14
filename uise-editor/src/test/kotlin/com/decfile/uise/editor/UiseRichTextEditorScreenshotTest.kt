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

package com.decfile.uise.editor

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.components.GalleryScreenshotTest
import com.decfile.uise.theme.UiseTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

class UiseRichTextEditorInlineScreenshotTest : GalleryScreenshotTest("richtexteditor_inline", { UiseRichTextEditorInlineGallery() })

class UiseRichTextEditorBlocksScreenshotTest : GalleryScreenshotTest("richtexteditor_blocks", { UiseRichTextEditorBlocksGallery() })

class UiseRichTextEditorModesScreenshotTest : GalleryScreenshotTest("richtexteditor_modes", { UiseRichTextEditorModesGallery() })

private const val MORE = "More formatting options"

/** The open menus of the toolbar: they are popups, so the whole screen is captured. */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xxhdpi")
class UiseRichTextToolbarMenuScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun capture(
        buttons: List<String>,
        variant: String,
        dark: Boolean = false,
        direction: LayoutDirection = LayoutDirection.Ltr,
    ) {
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                UiseTheme(darkTheme = dark) { UiseRichTextToolbarMenuGallery() }
            }
        }
        for (button in buttons) {
            composeRule.onNodeWithContentDescription(button).performClick()
            composeRule.waitForIdle()
        }
        captureScreenRoboImage("src/test/snapshots/richtexteditor_menu_$variant.png")
    }

    @Test
    fun overflowLight() = capture(listOf(MORE), "overflow_light_100")

    @Test
    fun overflowDark() = capture(listOf(MORE), "overflow_dark_100", dark = true)

    @Test
    fun overflowRightToLeft() = capture(listOf(MORE), "overflow_rtl_100", direction = LayoutDirection.Rtl)

    @Test
    fun modeLight() = capture(listOf("Editing mode"), "mode_light_100")

    @Test
    fun headingLight() = capture(listOf(MORE, "Heading"), "heading_light_100")
}
