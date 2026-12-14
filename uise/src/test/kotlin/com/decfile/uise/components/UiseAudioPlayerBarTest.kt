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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xxhdpi")
class UiseAudioPlayerBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<UiseAudioPlayerEvent>()
    private var state by
        mutableStateOf(
            UiseAudioPlayerState(title = "Maria", positionMs = 5_000, durationMs = 100_000, waveform = SampleWaveform),
        )

    private fun show() {
        composeRule.setContent { UiseTheme { UiseAudioPlayerBar(state, onEvent = { events += it }) } }
    }

    private fun progress() = composeRule.onNodeWithContentDescription("Position")

    private fun seeks() = events.filterIsInstance<UiseAudioPlayerEvent.Seek>()

    @Test
    fun playAndPauseFollowTheState() {
        show()
        composeRule.onNodeWithContentDescription("Play").performClick()
        state = state.copy(playing = true)
        composeRule.onNodeWithContentDescription("Pause").performClick()
        composeRule.runOnIdle {
            assertEquals(listOf(UiseAudioPlayerEvent.Play, UiseAudioPlayerEvent.Pause), events)
        }
    }

    @Test
    fun closeAndTitleAreReported() {
        show()
        composeRule.onNodeWithContentDescription("Close player").performClick()
        composeRule.onNodeWithText("Maria").performClick()
        composeRule.runOnIdle {
            assertEquals(listOf(UiseAudioPlayerEvent.Close, UiseAudioPlayerEvent.TitleClick), events)
        }
    }

    @Test
    fun aTitleThatCannotBeClickedIsNoButton() {
        state = state.copy(titleClickable = false)
        show()
        composeRule.onNodeWithText("Maria").assert(!hasClickAction())
    }

    @Test
    fun theSpeedButtonSaysTheSpeedOnce() {
        state = state.copy(speed = 1.5f)
        show()
        composeRule
            .onNodeWithContentDescription("Playback speed")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "1.5×"))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
    }

    @Test
    fun theSpeedIsChosenFromTheList() {
        state = state.copy(speed = 1.5f)
        show()
        composeRule.onNodeWithContentDescription("Playback speed").performClick()
        listOf("0.5×", "0.75×", "1×", "1.25×", "2×").forEach { composeRule.onNodeWithText(it).assertExists() }
        composeRule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)).assertIsSelected()
        composeRule.onNodeWithText("1.25×").performClick()
        composeRule.runOnIdle { assertEquals(listOf(UiseAudioPlayerEvent.Speed(1.25f)), events) }
    }

    @Test
    fun aTapOnTheProgressSeeksOnce() {
        show()
        progress().performTouchInput { click(center) }
        composeRule.runOnIdle {
            assertEquals(1, seeks().size)
            assertEquals(50_000f, seeks().single().positionMs.toFloat(), 2_000f)
        }
    }

    @Test
    fun aDragIsReportedOnceAtTheReleaseAndShowsTheFinger() {
        show()
        progress().performTouchInput {
            down(centerLeft)
            moveTo(center)
            moveTo(percentOffset(0.75f, 0.5f))
        }
        composeRule.runOnIdle { assertTrue(seeks().isEmpty()) }
        // What the caller says meanwhile is not shown.
        state = state.copy(positionMs = 9_000)
        composeRule.onNodeWithText("1:15").assertExists()
        composeRule.onNodeWithText("0:09").assertDoesNotExist()
        progress().performTouchInput { up() }
        composeRule.runOnIdle {
            assertEquals(1, seeks().size)
            assertEquals(75_000f, seeks().single().positionMs.toFloat(), 2_000f)
        }
        composeRule.onNodeWithText("0:09").assertExists()
    }

    @Test
    fun aScreenReaderCanSeek() {
        show()
        progress().performSemanticsAction(SemanticsActions.SetProgress) { it(0.25f) }
        composeRule.runOnIdle { assertEquals(listOf(UiseAudioPlayerEvent.Seek(25_000)), events) }
    }

    @Test
    fun loadingNeitherPlaysNorSeeks() {
        state = state.copy(loading = true)
        show()
        composeRule.onNodeWithContentDescription("Loading").assertIsNotEnabled()
        progress().performTouchInput { click(center) }
        composeRule.runOnIdle { assertTrue(events.isEmpty()) }
    }

    @Test
    fun anUnknownDurationCannotBeSeeked() {
        state = state.copy(durationMs = 0)
        show()
        composeRule.onNodeWithText("–:––").assertExists()
        progress().performTouchInput { click(center) }
        composeRule.runOnIdle { assertTrue(events.isEmpty()) }
    }

    @Test
    fun aLongTitleIsCutAndItsDateIsNot() {
        val title = "Alexandra Konstantinopolskaya-Vishnevetskaya the Third"
        state = state.copy(title = title, titleTail = "Yesterday, 09:15")
        show()
        assertTrue(layoutOf(title).isLineEllipsized(0))
        assertWhole("Yesterday, 09:15")
    }

    @Test
    fun aShortTitleSharesItsLineWithTheDate() {
        state = state.copy(title = "Al", titleTail = "Today, 14:32")
        show()
        assertWhole(" · Today, 14:32")
    }

    @Test
    fun atALargeFontTheDateGoesUnderTheName() {
        state = state.copy(titleTail = "Yesterday, 09:15", earpiece = true)
        composeRule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, 1.5f)) {
                UiseTheme { UiseAudioPlayerBar(state, onEvent = {}) }
            }
        }
        composeRule.onNodeWithText(" · ", substring = true, useUnmergedTree = true).assertDoesNotExist()
        assertWhole("Yesterday, 09:15")
        assertFalse(layoutOf("Maria").isLineEllipsized(0))
    }

    private fun assertWhole(part: String) {
        val layout = layoutOf(part)
        assertFalse(layout.isLineEllipsized(0))
        assertEquals(layout.layoutInput.text.length, layout.getLineEnd(0, visibleEnd = true))
    }

    private fun layoutOf(text: String): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        composeRule
            .onNodeWithText(text, substring = true, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        return layouts.single()
    }
}
