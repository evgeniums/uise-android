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

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.decfile.uise.components.UiseCropRange
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.components.UiseListRowDefaults
import com.decfile.uise.theme.UiseTheme
import com.decfile.uise.R as UiseR

/** How far a finger on the microphone button has slid toward cancel and toward lock, each 0..1. */
@Immutable
data class UiseVoiceSlide(
    val toCancel: Float,
    val toLock: Float,
) {
    companion object {
        val None = UiseVoiceSlide(0f, 0f)
    }
}

/** Defaults of the voice recorder. */
object UiseVoiceRecorderDefaults {
    val ButtonSize = 48.dp

    /** How long a finger rests on the button before recording starts: a shorter tap never opens the microphone. */
    const val HOLD_DELAY_MILLIS = 500L

    /** How much the button grows while it is held. */
    const val HELD_SCALE = 1.25f

    /** How far up the finger slides to lock. */
    val LockDistance = 80.dp

    /** How far toward the start edge the finger slides to cancel … */
    val CancelDistance = 120.dp

    /** … but never more than this part of the window's width. */
    const val CANCEL_WINDOW_FRACTION = 0.4f

    /** How long a hint above the button stays. */
    const val HINT_MILLIS = 3000L

    val HintMaxWidth = 250.dp

    /** From how long a recording leaving it asks first. */
    const val CONFIRM_DISCARD_MILLIS = 5000L

    /** The record dot is lit this long, then dim as long. */
    const val BLINK_MILLIS = 500L

    const val DOT_DIM_ALPHA = 0.24f
}

/** What a recording begins with: the keyboard closes, the phone buzzes and the caller is told. */
@Composable
internal fun rememberRecordingStart(onEvent: (UiseVoiceRecorderEvent) -> Unit): (locked: Boolean) -> Unit {
    val haptics = LocalHapticFeedback.current
    val keyboard = LocalSoftwareKeyboardController.current
    val vibrate = rememberStartVibration()
    val currentOnEvent by rememberUpdatedState(onEvent)
    return remember(haptics, keyboard, vibrate) {
        { locked ->
            keyboard?.hide()
            if (!vibrate()) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            currentOnEvent(UiseVoiceRecorderEvent.Start(locked))
        }
    }
}

/** How a finger left the button before recording started. */
private enum class EarlyEnd { Lifted, Taken }

/** The finger on the button, kept across recompositions. */
private class Finger {
    var gesture: VoiceHoldGesture? = null

    /** The caller moved to Held for this press. */
    var wasHeld = false
}

/**
 * The microphone button. Held for [UiseVoiceRecorderDefaults.HOLD_DELAY_MILLIS], it asks to start recording; the
 * finger then slides toward the start edge to cancel, slides up to lock, or is lifted to send. A finger lifted or taken
 * away sooner starts nothing. After the start, a finger that the system takes away locks. A screen reader and a
 * keyboard cannot hold and slide, so their click starts a locked recording at once.
 *
 * The button only reports what the user did; [held] comes from the caller's state. If the caller leaves the held phase
 * while the finger is still down, lifting it does nothing.
 *
 * @param held the caller's recorder is in [UiseVoiceRecorderPhase.Held]: the button is highlighted and grown.
 * @param onEvent [UiseVoiceRecorderEvent.Start], [UiseVoiceRecorderEvent.Lock], [UiseVoiceRecorderEvent.Cancel] and
 *   [UiseVoiceRecorderEvent.Send], the last with no comment and the whole recording.
 * @param enabled false when the caller does not allow recording now; a press then only calls [onDisabledPress].
 * @param disabledReason what a screen reader says about the disabled button.
 * @param onSlide how far the held finger has slid, for hints beside the button.
 * @param onTap the finger was lifted before recording started.
 */
@Composable
fun UiseVoiceMicButton(
    held: Boolean,
    onEvent: (UiseVoiceRecorderEvent) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    disabledReason: String? = null,
    onSlide: (UiseVoiceSlide) -> Unit = {},
    onDisabledPress: () -> Unit = {},
    onTap: () -> Unit = {},
) {
    val colors = UiseTheme.colors
    val haptics = LocalHapticFeedback.current
    val window = LocalWindowInfo.current
    val rightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl

    val currentHeld by rememberUpdatedState(held)
    val currentEnabled by rememberUpdatedState(enabled)
    val currentOnEvent by rememberUpdatedState(onEvent)
    val currentOnSlide by rememberUpdatedState(onSlide)
    val currentOnDisabledPress by rememberUpdatedState(onDisabledPress)
    val currentOnTap by rememberUpdatedState(onTap)

    val finger = remember { Finger() }
    val coordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }
    SideEffect {
        val gesture = finger.gesture ?: return@SideEffect
        if (held) {
            finger.wasHeld = true
        } else if (finger.wasHeld) {
            gesture.abandon()
            currentOnSlide(UiseVoiceSlide.None)
        }
    }
    // A held recording with no finger on the button, as after a recreation: the finger was lost.
    LaunchedEffect(Unit) {
        if (currentHeld && finger.gesture == null) currentOnEvent(UiseVoiceRecorderEvent.Lock)
    }

    val start = rememberRecordingStart(onEvent)
    val currentStart by rememberUpdatedState(start)

    fun settle(outcome: VoiceHoldOutcome) {
        currentOnSlide(UiseVoiceSlide.None)
        when (outcome) {
            VoiceHoldOutcome.Send ->
                currentOnEvent(UiseVoiceRecorderEvent.Send("", UiseCropRange.Full))

            VoiceHoldOutcome.Lock -> {
                haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                currentOnEvent(UiseVoiceRecorderEvent.Lock)
            }

            VoiceHoldOutcome.Cancel -> {
                haptics.performHapticFeedback(HapticFeedbackType.Reject)
                currentOnEvent(UiseVoiceRecorderEvent.Cancel)
            }
        }
    }

    val gestures =
        Modifier
            .onPlaced { coordinates[0] = it }
            .pointerInput(rightToLeft) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    if (!currentEnabled) {
                        currentOnDisabledPress()
                        do {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                        } while (event.changes.any { it.pressed })
                        return@awaitEachGesture
                    }

                    // Positions are taken in the window: the button may move under a still finger, for example when
                    // the keyboard closes.
                    fun inWindow(local: Offset) = coordinates[0]?.takeIf { it.isAttached }?.localToWindow(local)

                    val origin = inWindow(down.position) ?: return@awaitEachGesture
                    val gesture =
                        VoiceHoldGesture(
                            lockDistance = UiseVoiceRecorderDefaults.LockDistance.toPx(),
                            cancelDistance =
                                minOf(
                                    UiseVoiceRecorderDefaults.CancelDistance.toPx(),
                                    window.containerSize.width * UiseVoiceRecorderDefaults.CANCEL_WINDOW_FRACTION,
                                ),
                            slop = viewConfiguration.touchSlop,
                            rightToLeft = rightToLeft,
                        )

                    // Nothing is recorded until the finger has rested: a tap must not open the microphone.
                    var position = down.position
                    val early =
                        withTimeoutOrNull<EarlyEnd>(UiseVoiceRecorderDefaults.HOLD_DELAY_MILLIS) {
                            var end: EarlyEnd? = null
                            while (end == null) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                end =
                                    when {
                                        change == null || (!change.pressed && change.isConsumed) -> EarlyEnd.Taken
                                        !change.pressed -> EarlyEnd.Lifted
                                        else -> null
                                    }
                                if (change != null) position = change.position
                                event.changes.forEach { it.consume() }
                            }
                            end
                        }
                    if (early == EarlyEnd.Lifted) currentOnTap()
                    // Recording may have stopped being allowed while the finger rested.
                    if (early != null || !currentEnabled) return@awaitEachGesture

                    finger.gesture = gesture
                    finger.wasHeld = false
                    try {
                        currentStart(false)
                        // A finger that slid while it was resting has already come this far.
                        inWindow(position)?.let { gesture.move(it.x - origin.x, it.y - origin.y) }?.let(::settle)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            // A release that arrives already consumed is how a cancelled gesture looks.
                            val taken = change == null || (!change.pressed && change.isConsumed)
                            // Other fingers on the button are swallowed: they neither end the gesture nor pass on.
                            event.changes.forEach { it.consume() }
                            val outcome =
                                when {
                                    taken -> gesture.lose()
                                    !change.pressed -> gesture.release()
                                    else ->
                                        inWindow(change.position)?.let {
                                            gesture.move(it.x - origin.x, it.y - origin.y)
                                        }
                                }
                            if (outcome != null) {
                                settle(outcome)
                            } else if (!gesture.finished) {
                                currentOnSlide(UiseVoiceSlide(gesture.toCancel, gesture.toLock))
                            }
                            if (taken || !change.pressed) break
                        }
                    } finally {
                        // Reached with an outcome still open only when the button itself goes away mid-gesture.
                        gesture.lose()?.let(::settle)
                        finger.gesture = null
                    }
                }
            }

    val description = stringResource(R.string.uise_voice_record)
    val startLabel = stringResource(R.string.uise_voice_start)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (held) UiseVoiceRecorderDefaults.HELD_SCALE else 1f,
        animationSpec = UiseTheme.motion.short(),
        label = "microphone scale",
    )

    Box(
        modifier =
            modifier
                .size(UiseVoiceRecorderDefaults.ButtonSize)
                .alpha(if (enabled) 1f else UiseListRowDefaults.DisabledAlpha)
                .semantics(mergeDescendants = true) {
                    contentDescription = description
                    role = Role.Button
                    if (enabled) {
                        onClick(startLabel) {
                            start(true)
                            true
                        }
                    } else {
                        disabled()
                        if (disabledReason != null) stateDescription = disabledReason
                    }
                }.onKeyEvent {
                    val activates = it.key == Key.Enter || it.key == Key.DirectionCenter || it.key == Key.Spacebar
                    if (activates && it.type == KeyEventType.KeyUp) {
                        if (enabled) start(true) else currentOnDisabledPress()
                    }
                    activates
                }.focusable(interactionSource = interaction)
                .then(gestures)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.background(
                    color = if (held) colors.primary else colors.primaryContainer,
                    shape = CircleShape,
                ),
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (held) colors.onPrimary else colors.onPrimaryContainer
        UiseIcon(painterResource(UiseR.drawable.uise_ic_microphone), contentDescription = null, tint = tint)
        if (focused) {
            Box(Modifier.size(UiseVoiceRecorderDefaults.ButtonSize).background(tint.copy(alpha = 0.12f), CircleShape))
        }
    }
}
