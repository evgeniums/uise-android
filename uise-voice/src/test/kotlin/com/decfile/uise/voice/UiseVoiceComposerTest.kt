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

import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.components.UiseCropRange
import com.decfile.uise.theme.UiseTheme
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Held
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Idle
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Listening
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Paused
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Pinned
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xxhdpi")
class UiseVoiceComposerTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val start = UiseVoiceRecorderEvent.Start(locked = false)
    private val cancel = UiseVoiceRecorderEvent.Cancel
    private val lock = UiseVoiceRecorderEvent.Lock

    private var state by mutableStateOf(UiseVoiceRecorderState())
    private val events = mutableListOf<UiseVoiceRecorderEvent>()
    private var clickedAbove = 0

    private fun show(direction: LayoutDirection = LayoutDirection.Ltr) {
        fun onEvent(event: UiseVoiceRecorderEvent) {
            events += event
            state = state.reduce(event)
        }
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                UiseTheme {
                    val discard = rememberUiseVoiceDiscardState()
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            Box(Modifier.fillMaxSize().clickable { clickedAbove++ }.testTag("above"))
                            UiseVoiceRecorderScrim(state, ::onEvent, discard, Modifier.matchParentSize().testTag("scrim"))
                        }
                        UiseVoiceComposer(
                            state = state,
                            onEvent = ::onEvent,
                            hasContent = false,
                            onSendText = {},
                            discardState = discard,
                        ) {
                            Text("The field", Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    private fun named(description: String) = composeRule.onNodeWithContentDescription(description)

    private fun text(text: String) = composeRule.onNodeWithText(text)

    private fun mic() = named("Record voice message")

    /** Puts a finger on the microphone and rests it until the recording starts. */
    private fun hold() {
        mic().performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(UiseVoiceRecorderDefaults.HOLD_DELAY_MILLIS)
        composeRule.waitForIdle()
    }

    private fun back() {
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    private fun tapAbove() {
        composeRule.onNodeWithTag("scrim").performTouchInput {
            down(center)
            up()
        }
        composeRule.waitForIdle()
    }

    private fun recording(
        phase: UiseVoiceRecorderPhase,
        elapsedMs: Long = 8_000,
    ) = UiseVoiceRecorderState(phase, elapsedMs, waveform = List(100) { it % 40 * 6 })

    @Test
    fun whileIdleTheCallersFieldIsThereAndNothingCoversWhatIsAbove() {
        show()
        text("The field").assertExists()
        composeRule.onNodeWithTag("scrim").assertDoesNotExist()
        composeRule.onNodeWithTag("above").performClick()
        composeRule.runOnIdle { assertEquals(1, clickedAbove) }
    }

    @Test
    fun holdingPutsTheRecorderInTheFieldsPlaceAndTheGestureGoesOn() {
        show()
        hold()
        text("The field").assertDoesNotExist()
        named("0 seconds").assertExists()
        // The same button still follows the finger after the row has changed.
        mic().performTouchInput { moveTo(center + Offset(-130.dp.toPx(), 0f)) }
        composeRule.waitForIdle()
        assertEquals(listOf(start, cancel), events)
        text("The field").assertExists()
    }

    @Test
    fun theAccessibleStartGivesDeletePauseAndSend() {
        show()
        mic().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        assertEquals(Pinned, state.phase)
        named("Delete recording").assertExists()
        named("Pause recording").assertExists()
        named("Send voice message").assertExists()
        state = state.copy(elapsedMs = 12_300)
        composeRule.waitForIdle()
        named("12 seconds").assertExists()
    }

    @Test
    fun pausingShowsTheRecordingAndResumingGoesBack() {
        state = recording(Pinned)
        show()
        named("Pause recording").performClick()
        composeRule.waitForIdle()
        assertEquals(Paused, state.phase)
        named("Listen").assertExists()
        named("Waveform").assertExists()
        text("Add a comment").assertExists()
        named("Resume recording").performClick()
        composeRule.waitForIdle()
        assertEquals(Pinned, state.phase)
        named("Listen").assertDoesNotExist()
    }

    @Test
    fun aScreenReaderKeepsItsPlaceAsTheRecorderMoves() {
        show()
        fun id(description: String) = named(description).fetchSemanticsNode().id

        val button = id("Record voice message")
        mic().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        assertEquals(button, id("Send voice message"))

        val pause = id("Pause recording")
        val delete = id("Delete recording")
        named("Pause recording").performClick()
        composeRule.waitForIdle()
        assertEquals(pause, id("Resume recording"))
        assertEquals(delete, id("Delete recording"))
        assertEquals(button, id("Send voice message"))
    }

    @Test
    fun whilePlayingResumeIsOffAndTheTimeReadsPositionOfLength() {
        state = recording(Paused)
        show()
        named("Listen").performClick()
        composeRule.waitForIdle()
        assertEquals(Listening, state.phase)
        state = state.copy(playbackMs = 3_200)
        composeRule.waitForIdle()
        named("Resume recording").assertIsNotEnabled()
        named("3 of 8 seconds").assertExists()
        named("Pause playback").performClick()
        composeRule.waitForIdle()
        assertEquals(Paused, state.phase)
    }

    @Test
    fun sendCarriesTheCommentAndTheCrop() {
        state = recording(Paused)
        show()
        text("Add a comment").performTextInput("See you")
        composeRule.waitForIdle()
        named("Start of the recording").performSemanticsAction(SemanticsActions.SetProgress) { it(0.25f) }
        composeRule.waitForIdle()
        assertEquals(0.25f, state.crop.start, 0.001f)
        named("6 seconds").assertExists()
        named("Send voice message").performClick()
        composeRule.waitForIdle()
        assertEquals(UiseVoiceRecorderEvent.Send("See you", UiseCropRange(0.25f, 1f)), events.last())
        assertEquals(Idle, state.phase)
    }

    @Test
    fun theTrashButtonNeverAsks() {
        state = recording(Pinned, elapsedMs = 60_000)
        show()
        named("Delete recording").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf<UiseVoiceRecorderEvent>(cancel), events)
        text("Discard voice message?").assertDoesNotExist()
    }

    @Test
    fun backDiscardsAShortRecording() {
        state = recording(Pinned, elapsedMs = 4_900)
        show()
        back()
        assertEquals(listOf<UiseVoiceRecorderEvent>(cancel), events)
    }

    @Test
    fun backAsksAboutALongOneAndKeepKeepsIt() {
        state = recording(Pinned)
        show()
        back()
        text("Discard voice message?").assertExists()
        text("Keep").performClick()
        composeRule.waitForIdle()
        text("Discard voice message?").assertDoesNotExist()
        assertEquals(emptyList<UiseVoiceRecorderEvent>(), events)
        assertEquals(Pinned, state.phase)
    }

    @Test
    fun discardInTheQuestionDiscards() {
        state = recording(Paused)
        show()
        tapAbove()
        text("Discard").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf<UiseVoiceRecorderEvent>(cancel), events)
        assertEquals(Idle, state.phase)
    }

    @Test
    fun theQuestionGoesWhenTheRecordingEndsByOtherMeans() {
        state = recording(Pinned)
        show()
        back()
        state = UiseVoiceRecorderState()
        composeRule.waitForIdle()
        text("Discard voice message?").assertDoesNotExist()
        // And does not come back with the next recording.
        state = recording(Pinned)
        composeRule.waitForIdle()
        text("Discard voice message?").assertDoesNotExist()
    }

    @Test
    fun backWhileHeldLocksFirst() {
        show()
        hold()
        back()
        assertEquals(listOf(start, lock, cancel), events)
        assertEquals(Idle, state.phase)
    }

    @Test
    fun theScrimTakesTouchesFromWhatIsAbove() {
        state = recording(Pinned, elapsedMs = 1_000)
        show()
        composeRule.onNodeWithTag("above").performClick()
        composeRule.waitForIdle()
        assertEquals(0, clickedAbove)
        assertEquals(listOf<UiseVoiceRecorderEvent>(cancel), events)
    }

    @Test
    fun aDragOrALostTouchOnTheScrimDiscardsNothing() {
        state = recording(Pinned, elapsedMs = 1_000)
        show()
        composeRule.onNodeWithTag("scrim").performTouchInput {
            down(center)
            moveTo(center + Offset(0f, -100.dp.toPx()))
            up()
        }
        composeRule.onNodeWithTag("scrim").performTouchInput {
            down(center)
            cancel()
        }
        composeRule.waitForIdle()
        assertEquals(emptyList<UiseVoiceRecorderEvent>(), events)
    }

    @Test
    fun aTapAboveWhileHeldDoesNothing() {
        show()
        hold()
        state = state.copy(elapsedMs = 1_000)
        composeRule.onNodeWithTag("scrim").performTouchInput {
            down(1, center)
            up(1)
        }
        composeRule.waitForIdle()
        assertEquals(Held, state.phase)
        assertEquals(listOf<UiseVoiceRecorderEvent>(start), events)
    }

    @Test
    fun aTouchThatBeganWhileHeldDoesNotCountAfterTheLock() {
        show()
        hold()
        composeRule.onNodeWithTag("scrim").performTouchInput { down(1, center) }
        state = state.copy(phase = Pinned, elapsedMs = 1_000)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("scrim").performTouchInput { up(1) }
        composeRule.waitForIdle()
        assertEquals(Pinned, state.phase)
        assertEquals(listOf<UiseVoiceRecorderEvent>(start), events)
    }

    @Test
    fun aScreenReaderIsToldWhatTheRecorderDoes() {
        show()
        named("Recording").assertDoesNotExist()
        state = recording(Pinned)
        composeRule.waitForIdle()
        named("Recording").assertExists()
        state = recording(Paused)
        composeRule.waitForIdle()
        named("Recording paused").assertExists()
        state = UiseVoiceRecorderState()
        composeRule.waitForIdle()
        named("Recording stopped").assertExists()
    }

    @Test
    fun rightToLeftTheButtonsMirror() {
        state = recording(Pinned, elapsedMs = 1_000)
        show(direction = LayoutDirection.Rtl)
        named("Delete recording").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf<UiseVoiceRecorderEvent>(cancel), events)
    }
}
