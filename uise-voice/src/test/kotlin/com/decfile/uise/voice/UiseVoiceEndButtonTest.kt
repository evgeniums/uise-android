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

import android.content.Context
import android.os.VibrationAttributes
import android.os.VibratorManager
import android.view.KeyEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.components.UiseCropRange
import com.decfile.uise.theme.UiseTheme
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Held
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Idle
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Paused
import com.decfile.uise.voice.UiseVoiceRecorderPhase.Pinned
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xxhdpi")
class UiseVoiceEndButtonTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val start = UiseVoiceRecorderEvent.Start(locked = false)
    private val startLocked = UiseVoiceRecorderEvent.Start(locked = true)
    private val lock = UiseVoiceRecorderEvent.Lock
    private val cancel = UiseVoiceRecorderEvent.Cancel
    private val send = UiseVoiceRecorderEvent.Send("", UiseCropRange.Full)

    private var state by mutableStateOf(UiseVoiceRecorderState())
    private var hasContent by mutableStateOf(false)
    private var voiceEnabled by mutableStateOf(true)
    private var bottom by mutableStateOf(0.dp)
    private val events = mutableListOf<UiseVoiceRecorderEvent>()
    private val haptics = mutableListOf<HapticFeedbackType>()
    private var slide = UiseVoiceSlide.None
    private var textSent = 0

    private fun show(
        voiceAvailable: Boolean = true,
        direction: LayoutDirection = LayoutDirection.Ltr,
    ) {
        val feedback =
            object : HapticFeedback {
                override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                    haptics += hapticFeedbackType
                }
            }
        composeRule.setContent {
            CompositionLocalProvider(
                LocalHapticFeedback provides feedback,
                LocalLayoutDirection provides direction,
            ) {
                UiseTheme {
                    Box(Modifier.fillMaxSize().padding(bottom = bottom), contentAlignment = Alignment.BottomEnd) {
                        UiseVoiceEndButton(
                            state = state,
                            onEvent = {
                                events += it
                                state = state.reduce(it)
                            },
                            hasContent = hasContent,
                            onSendText = { textSent++ },
                            voiceAvailable = voiceAvailable,
                            voiceEnabled = voiceEnabled,
                            disabledReason = "Not during a call",
                            onSlide = { slide = it },
                        )
                    }
                }
            }
        }
    }

    private fun mic() = composeRule.onNodeWithContentDescription("Record voice message")

    private fun touch(block: TouchInjectionScope.() -> Unit) {
        mic().performTouchInput(block)
        composeRule.waitForIdle()
    }

    /** Puts a finger on the button, rests it until the recording starts, and goes on with [then]. */
    private fun hold(then: (TouchInjectionScope.() -> Unit)? = null) {
        touch { down(center) }
        composeRule.mainClock.advanceTimeBy(UiseVoiceRecorderDefaults.HOLD_DELAY_MILLIS)
        composeRule.waitForIdle()
        if (then != null) touch(then)
    }

    private fun vibrationUsage(): Int? {
        val vibrator = ApplicationProvider.getApplicationContext<Context>().getSystemService(VibratorManager::class.java).defaultVibrator
        return (shadowOf(vibrator).vibrationAttributesFromLastVibration as VibrationAttributes?)?.usage
    }

    private fun TouchInjectionScope.slideBy(
        x: Float = 0f,
        y: Float = 0f,
    ) {
        for (step in 1..10) moveTo(center + Offset(x.dp.toPx(), y.dp.toPx()) * (step / 10f))
    }

    @Test
    fun theButtonIsTheMicrophoneUntilThereIsSomethingToSend() {
        show()
        mic().assertExists()
        hasContent = true
        composeRule.onNodeWithContentDescription("Send").performClick()
        mic().assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(1, textSent) }
    }

    @Test
    fun withoutVoiceMessagesItIsAlwaysSend() {
        show(voiceAvailable = false)
        composeRule.onNodeWithContentDescription("Send").assertIsNotEnabled()
        mic().assertDoesNotExist()
    }

    @Test
    fun holdingAndLettingGoSends() {
        show()
        hold()
        assertEquals(Held, state.phase)
        // Asked for as media vibration, so that it is felt with touch feedback turned off.
        assertEquals(VibrationAttributes.USAGE_MEDIA, vibrationUsage())
        touch { up() }
        assertEquals(listOf(start, send), events)
        assertEquals(Idle, state.phase)
        assertEquals(emptyList<HapticFeedbackType>(), haptics)
    }

    @Test
    fun withoutAVibratorTheStartIsStillTicked() {
        val manager = ApplicationProvider.getApplicationContext<Context>().getSystemService(VibratorManager::class.java)
        shadowOf(manager.defaultVibrator).setHasVibrator(false)
        show()
        hold()
        assertEquals(listOf(HapticFeedbackType.LongPress), haptics)
        assertEquals(null, vibrationUsage())
    }

    @Test
    fun aTapRecordsNothingAndSaysToHold() {
        show()
        touch {
            down(center)
            up()
        }
        composeRule.onNodeWithText("Hold to record, release to send").assertExists()
        composeRule.mainClock.advanceTimeBy(UiseVoiceRecorderDefaults.HINT_MILLIS)
        composeRule.onNodeWithText("Hold to record, release to send").assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(emptyList<UiseVoiceRecorderEvent>(), events) }
        assertEquals(null, vibrationUsage())
        assertEquals(emptyList<HapticFeedbackType>(), haptics)
    }

    @Test
    fun recordingStartsOnlyAfterTheFingerHasRested() {
        composeRule.mainClock.autoAdvance = false
        show()
        mic().performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(UiseVoiceRecorderDefaults.HOLD_DELAY_MILLIS - 20, ignoreFrameDuration = true)
        composeRule.runOnIdle { assertEquals(emptyList<UiseVoiceRecorderEvent>(), events) }
        composeRule.mainClock.advanceTimeBy(40, ignoreFrameDuration = true)
        composeRule.runOnIdle { assertEquals(listOf<UiseVoiceRecorderEvent>(start), events) }
    }

    @Test
    fun aTouchTakenBeforeTheStartIsNeitherARecordingNorATap() {
        show()
        touch {
            down(center)
            cancel()
        }
        composeRule.mainClock.advanceTimeBy(UiseVoiceRecorderDefaults.HOLD_DELAY_MILLIS)
        composeRule.onNodeWithText("Hold to record, release to send").assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(emptyList<UiseVoiceRecorderEvent>(), events) }
    }

    @Test
    fun recordingDisallowedWhileTheFingerRestsStartsNothing() {
        show()
        touch { down(center) }
        voiceEnabled = false
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(UiseVoiceRecorderDefaults.HOLD_DELAY_MILLIS)
        composeRule.runOnIdle { assertEquals(emptyList<UiseVoiceRecorderEvent>(), events) }
    }

    @Test
    fun aSlideMadeBeforeTheStartCounts() {
        composeRule.mainClock.autoAdvance = false
        show()
        mic().performTouchInput {
            down(center)
            moveTo(center + Offset(0f, -90.dp.toPx()), delayMillis = 0)
        }
        composeRule.mainClock.advanceTimeBy(UiseVoiceRecorderDefaults.HOLD_DELAY_MILLIS + 20, ignoreFrameDuration = true)
        composeRule.runOnIdle { assertEquals(listOf(start, lock), events) }
    }

    @Test
    fun theMicrophoneStaysWhileHeldEvenWithSomethingToSend() {
        show()
        hold()
        hasContent = true
        composeRule.waitForIdle()
        mic().assertExists()
        touch { up() }
        assertEquals(listOf(start, send), events)
    }

    @Test
    fun slidingTowardTheStartCancels() {
        show()
        hold { slideBy(x = -130f) }
        assertEquals(listOf(start, cancel), events)
        assertEquals(Idle, state.phase)
        assertEquals(UiseVoiceSlide.None, slide)
        assertEquals(listOf(HapticFeedbackType.Reject), haptics)
        touch { up() }
        assertEquals(listOf(start, cancel), events)
    }

    @Test
    fun theSlideIsReportedOnTheWay() {
        show()
        hold { slideBy(x = -60f) }
        assertEquals(0.5f, slide.toCancel, 0.01f)
        assertEquals(0f, slide.toLock)
        touch { up() }
        assertEquals(UiseVoiceSlide.None, slide)
    }

    @Test
    fun slidingUpLocksAndLettingGoThenSendsNothing() {
        show()
        hold { slideBy(y = -90f) }
        assertEquals(Pinned, state.phase)
        assertEquals(HapticFeedbackType.GestureThresholdActivate, haptics.last())
        // The microphone has given its place to Send, under the same finger.
        composeRule.onRoot().performTouchInput { up() }
        composeRule.runOnIdle { assertEquals(listOf(start, lock), events) }
        composeRule.onNodeWithContentDescription("Send voice message").performClick()
        composeRule.runOnIdle {
            assertEquals(listOf(start, lock, send), events)
            assertEquals(Idle, state.phase)
        }
    }

    @Test
    fun rightToLeftCancelIsToTheRight() {
        show(direction = LayoutDirection.Rtl)
        hold {
            slideBy(x = 130f)
            up()
        }
        assertEquals(listOf(start, cancel), events)
    }

    @Test
    fun aLostTouchLocks() {
        show()
        hold { slideBy(x = -60f) }
        touch { cancel() }
        assertEquals(listOf(start, lock), events)
        assertEquals(Pinned, state.phase)
    }

    @Test
    fun aSecondFingerChangesNothing() {
        show()
        hold()
        touch {
            down(1, center + Offset(4f, 4f))
            moveTo(1, center + Offset(-500f, 0f))
            up(1)
        }
        assertEquals(listOf<UiseVoiceRecorderEvent>(start), events)
        touch { up(0) }
        assertEquals(listOf(start, send), events)
    }

    @Test
    fun aButtonThatMovesUnderAStillFingerDoesNotLock() {
        show()
        bottom = 300.dp
        composeRule.waitForIdle()
        // As when the keyboard closes on the press: the composer drops while the finger stays where it is.
        hold()
        bottom = 0.dp
        composeRule.waitForIdle()
        touch {
            // The same place on the screen is now 300 dp above the button.
            moveTo(center + Offset(0f, -300.dp.toPx()))
        }
        assertEquals(listOf<UiseVoiceRecorderEvent>(start), events)
        touch { up() }
        assertEquals(listOf(start, send), events)
    }

    @Test
    fun whenTheCallerEndsTheHoldLettingGoDoesNothing() {
        show()
        hold()
        // The recorder reached its limit and paused by itself.
        state = state.copy(phase = Paused)
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Send voice message").assertExists()
        composeRule.runOnIdle { assertEquals(listOf<UiseVoiceRecorderEvent>(start), events) }
        assertEquals(Paused, state.phase)
    }

    @Test
    fun aHeldStateWithNoFingerLocksOnce() {
        state = UiseVoiceRecorderState(phase = Held)
        show()
        composeRule.runOnIdle { assertEquals(listOf<UiseVoiceRecorderEvent>(lock), events) }
        assertEquals(Pinned, state.phase)
    }

    @Test
    fun aDisabledButtonSaysWhyAndStartsNothing() {
        voiceEnabled = false
        show()
        mic().assertIsNotEnabled()
        composeRule.onNodeWithText("Not during a call").assertDoesNotExist()
        touch {
            down(center)
            up()
        }
        composeRule.onNodeWithText("Not during a call").assertExists()
        composeRule.mainClock.advanceTimeBy(UiseVoiceRecorderDefaults.HINT_MILLIS)
        composeRule.onNodeWithText("Not during a call").assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(emptyList<UiseVoiceRecorderEvent>(), events) }
    }

    @Test
    fun theTooShortHintGoesAwayByItself() {
        composeRule.mainClock.autoAdvance = false
        state = UiseVoiceRecorderState(tooShort = true)
        show()
        composeRule.mainClock.advanceTimeBy(500)
        composeRule.onNodeWithText("Hold to record, release to send").assertExists()
        composeRule.mainClock.advanceTimeBy(UiseVoiceRecorderDefaults.HINT_MILLIS)
        composeRule.onNodeWithText("Hold to record, release to send").assertDoesNotExist()
        composeRule.runOnIdle {
            assertEquals(listOf<UiseVoiceRecorderEvent>(UiseVoiceRecorderEvent.TooShortHintShown), events)
        }
    }

    private fun hintBounds() = composeRule.onNodeWithText("Hold to record, release to send").getUnclippedBoundsInRoot()

    @Test
    fun theHintStaysOnTheScreenAboveTheButton() {
        state = UiseVoiceRecorderState(tooShort = true)
        show()
        val hint = hintBounds()
        val button = mic().getUnclippedBoundsInRoot()
        assertEquals(button.right.value, hint.right.value, 16f)
        assertTrue("$hint above $button", hint.bottom <= button.top)
        assertTrue("on the screen: $hint", hint.left >= 0.dp)
    }

    @Test
    fun rightToLeftTheHintStaysOnTheScreen() {
        state = UiseVoiceRecorderState(tooShort = true)
        show(direction = LayoutDirection.Rtl)
        val hint = hintBounds()
        val button = mic().getUnclippedBoundsInRoot()
        assertEquals(button.left.value, hint.left.value, 16f)
        assertTrue("on the screen: $hint", hint.left >= 0.dp && hint.right <= 360.dp)
    }

    @Test
    fun aScreenReaderStartsALockedRecording() {
        show()
        mic().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.runOnIdle { assertEquals(listOf<UiseVoiceRecorderEvent>(startLocked), events) }
        assertEquals(Pinned, state.phase)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun aKeyboardStartsALockedRecording() {
        show()
        mic().requestFocus()
        mic().performKeyInput { pressKey(Key(KeyEvent.KEYCODE_ENTER)) }
        composeRule.runOnIdle { assertEquals(listOf<UiseVoiceRecorderEvent>(startLocked), events) }
    }
}
