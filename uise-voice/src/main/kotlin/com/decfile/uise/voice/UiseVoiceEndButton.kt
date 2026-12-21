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

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.requestFocus
import androidx.compose.ui.semantics.focused
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.theme.UiseTheme
import kotlinx.coroutines.delay
import com.decfile.uise.R as UiseR

/**
 * The button at the end of a composer. While there is nothing to send it is the microphone; it becomes Send once
 * something is typed, and while a recording is locked or paused it sends the recording. It stays the microphone for as
 * long as it is held, so that the release is never lost.
 *
 * Above the microphone it shows a hint: after a tap too short to start recording or a recording that was too short
 * ([UiseVoiceRecorderState.tooShort]), and, with [disabledReason], when the disabled button is pressed.
 *
 * @param state the recorder, owned by the caller.
 * @param onEvent what the user did with the recording.
 * @param hasContent the composer has something to send besides a voice message. Pass false for blank text.
 * @param onSendText Send was pressed for that content.
 * @param voiceAvailable false where voice messages do not exist at all: the button is then always Send.
 * @param voiceEnabled false while recording is not allowed for now, for example during a call.
 * @param onSlide how far the held finger has slid.
 */
@Composable
fun UiseVoiceEndButton(
    state: UiseVoiceRecorderState,
    onEvent: (UiseVoiceRecorderEvent) -> Unit,
    hasContent: Boolean,
    onSendText: () -> Unit,
    modifier: Modifier = Modifier,
    voiceAvailable: Boolean = true,
    voiceEnabled: Boolean = true,
    disabledReason: String? = null,
    onSlide: (UiseVoiceSlide) -> Unit = {},
) {
    val phase = state.phase
    val showSend =
        when (phase) {
            UiseVoiceRecorderPhase.Idle -> hasContent || !voiceAvailable
            UiseVoiceRecorderPhase.Held -> false
            else -> true
        }

    val currentOnEvent by rememberUpdatedState(onEvent)
    LaunchedEffect(state.tooShort) {
        if (state.tooShort) {
            delay(UiseVoiceRecorderDefaults.HINT_MILLIS)
            currentOnEvent(UiseVoiceRecorderEvent.TooShortHintShown)
        }
    }
    var disabledPresses by remember { mutableIntStateOf(0) }
    var pressedDisabled by remember { mutableStateOf(false) }
    LaunchedEffect(disabledPresses) {
        if (disabledPresses > 0) {
            pressedDisabled = true
            delay(UiseVoiceRecorderDefaults.HINT_MILLIS)
            pressedDisabled = false
        }
    }
    var taps by remember { mutableIntStateOf(0) }
    var tapped by remember { mutableStateOf(false) }
    LaunchedEffect(taps) {
        if (taps > 0) {
            tapped = true
            delay(UiseVoiceRecorderDefaults.HINT_MILLIS)
            tapped = false
        }
    }
    val hint =
        when {
            showSend || phase != UiseVoiceRecorderPhase.Idle -> null
            !voiceEnabled -> disabledReason.takeIf { pressedDisabled }
            state.tooShort || tapped -> stringResource(R.string.uise_voice_hold_hint)
            else -> null
        }

    val recording = phase != UiseVoiceRecorderPhase.Idle
    val sendEnabled = recording || hasContent
    val send = {
        if (recording) {
            onEvent(UiseVoiceRecorderEvent.Send(state.comment, state.crop))
        } else {
            onSendText()
        }
    }
    val sendName = stringResource(if (recording) R.string.uise_voice_send else R.string.uise_voice_send_text)
    val recordName = stringResource(R.string.uise_voice_record)
    val startLabel = stringResource(R.string.uise_voice_start)
    val start = rememberRecordingStart(onEvent)
    val focus = remember { FocusRequester() }
    var hasFocus by remember { mutableStateOf(false) }

    Box(modifier = modifier.size(UiseVoiceRecorderDefaults.ButtonSize)) {
        Box(
            // To a screen reader this is one button whose name changes, not one that leaves for another: it stays on
            // it when the microphone turns into Send.
            modifier =
                Modifier
                    .focusRequester(focus)
                    .onFocusChanged { hasFocus = it.hasFocus }
                    .clearAndSetSemantics {
                        // The keyboard's focus is on the control inside; it is reported and moved from here.
                        focused = hasFocus
                        requestFocus { focus.requestFocus() }
                        role = Role.Button
                        contentDescription = if (showSend) sendName else recordName
                        if (showSend) {
                            if (sendEnabled) {
                                onClick {
                                    send()
                                    true
                                }
                            } else {
                                disabled()
                            }
                        } else if (voiceEnabled) {
                            onClick(startLabel) {
                                start(true)
                                true
                            }
                        } else {
                            disabled()
                            if (disabledReason != null) stateDescription = disabledReason
                        }
                    },
        ) {
            Crossfade(targetState = showSend, animationSpec = UiseTheme.motion.short(), label = "end button") { sends ->
                if (sends) {
                    SendButton(enabled = sendEnabled, onClick = send)
                } else {
                    UiseVoiceMicButton(
                        held = phase == UiseVoiceRecorderPhase.Held,
                        onEvent = onEvent,
                        enabled = voiceEnabled,
                        disabledReason = disabledReason,
                        onSlide = onSlide,
                        onDisabledPress = { disabledPresses++ },
                        onTap = { taps++ },
                    )
                }
            }
        }
        if (hint != null) HintBubble(hint, Modifier.align(Alignment.TopEnd))
    }
}

@Composable
private fun SendButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(UiseVoiceRecorderDefaults.ButtonSize),
        enabled = enabled,
        colors =
            IconButtonDefaults.filledIconButtonColors(
                containerColor = UiseTheme.colors.primary,
                contentColor = UiseTheme.colors.onPrimary,
            ),
    ) {
        UiseIcon(painterResource(UiseR.drawable.uise_ic_send), contentDescription = null)
    }
}

/** A short note above the button. It takes no room: the row below it does not move. */
@Composable
private fun HintBubble(
    text: String,
    modifier: Modifier = Modifier,
) {
    val gap = UiseTheme.spacing.md
    Surface(
        modifier =
            modifier
                .layout { measurable, _ ->
                    val maxWidth = UiseVoiceRecorderDefaults.HintMaxWidth.roundToPx()
                    val bubble = measurable.measure(Constraints(maxWidth = maxWidth))
                    // Its end at the end of the button, its bottom just above it. Placed by hand for each direction:
                    // placeRelative() does not mirror inside a layout of no width.
                    val x = if (layoutDirection == LayoutDirection.Ltr) -bubble.width else 0
                    layout(0, 0) { bubble.place(x, -bubble.height - gap.roundToPx()) }
                }.semantics { liveRegion = LiveRegionMode.Polite },
        shape = UiseTheme.shapes.smallShape,
        color = UiseTheme.colors.inverseSurface,
        contentColor = UiseTheme.colors.inverseOnSurface,
    ) {
        Text(
            text = text,
            style = UiseTheme.typography.material.bodyMedium,
            modifier = Modifier.padding(horizontal = UiseTheme.spacing.md, vertical = UiseTheme.spacing.sm),
        )
    }
}
