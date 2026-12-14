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

package com.decfile.uise.voice

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The question before a long recording is discarded; it is a window of its own, so no gallery holds it. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xxhdpi")
class UiseVoiceDiscardDialogScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun light() = capture("light_100")

    @Test
    fun darkLargeFont() = capture("dark_150", dark = true, fontScale = 1.5f)

    private fun capture(
        variant: String,
        dark: Boolean = false,
        fontScale: Float = 1f,
    ) {
        composeRule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                UiseTheme(darkTheme = dark) {
                    UiseVoiceComposer(
                        state = UiseVoiceRecorderState(UiseVoiceRecorderPhase.Pinned, elapsedMs = 8_000),
                        onEvent = {},
                        hasContent = false,
                        onSendText = {},
                        discardState = remember { UiseVoiceDiscardState(asking = true) },
                    ) {}
                }
            }
        }
        composeRule.onNode(isDialog()).captureRoboImage("src/test/snapshots/voice_discard_$variant.png")
    }
}
