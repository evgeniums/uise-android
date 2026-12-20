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

package com.decfile.uise.attach

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The sheet keeps clear of the insets it is given, and by default those are the bars and the cutout, never the keyboard. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UiseAttachSheetInsetsTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun theInsetsGivenToTheSheetKeepItsContentClear() {
        composeRule.setContent {
            UiseTheme {
                UiseAttachSheet(onPick = {}, onDismiss = {}, showCamera = true, contentWindowInsets = { WindowInsets(bottom = 100.dp) })
            }
        }
        composeRule.waitForIdle()

        val tile = composeRule.onNodeWithText("Photos").fetchSemanticsNode()
        val windowHeight = tile.layoutInfo.coordinates.let { var c = it; while (c.parentLayoutCoordinates != null) c = c.parentLayoutCoordinates!!; c.size.height }
        val clear = windowHeight - tile.boundsInRoot.bottom
        assertTrue("the content stands $clear px above the bottom, wanted at least ${100 * 3}", clear >= 100 * 3)
    }

    @Test
    fun theDefaultIsTheBarsAndNotTheKeyboard() {
        var bars = -1
        var keyboard = -1
        lateinit var view: android.view.View
        composeRule.setContent {
            view = LocalView.current
            val density = LocalDensity.current
            bars = UiseAttachSheetDefaults.windowInsets.getBottom(density)
            keyboard = WindowInsets.ime.getBottom(density)
        }
        composeRule.runOnUiThread {
            val insets =
                WindowInsetsCompat.Builder()
                    .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, 50))
                    .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, 500))
                    .build()
            ViewCompat.dispatchApplyWindowInsets(view, insets)
        }
        composeRule.waitForIdle()

        assertEquals("the keyboard is there for the test to mean something", 500, keyboard)
        assertEquals("the sheet keeps clear of the bar, not of the keyboard", 50, bars)
    }
}
