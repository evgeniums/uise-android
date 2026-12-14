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

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.theme.UiseTheme
import kotlin.math.roundToInt
import com.decfile.uise.R as UiseR

/**
 * A composer that records voice messages. While nothing is recorded it shows [composer], the caller's own field, with
 * the end button after it: the microphone, or Send. Holding the microphone puts the recorder in the field's place, and
 * a paused recording shows its card above.
 *
 * Back leaves the recording through [discardState], which asks before a long one is thrown away. Lay
 * [UiseVoiceRecorderScrim] over what is above, with the same [discardState], so that a tap outside does the same.
 * The composer adds no insets of its own.
 *
 * The parameters are those of [UiseVoiceEndButton].
 */
@Composable
fun UiseVoiceComposer(
    state: UiseVoiceRecorderState,
    onEvent: (UiseVoiceRecorderEvent) -> Unit,
    hasContent: Boolean,
    onSendText: () -> Unit,
    modifier: Modifier = Modifier,
    voiceAvailable: Boolean = true,
    voiceEnabled: Boolean = true,
    disabledReason: String? = null,
    discardState: UiseVoiceDiscardState = rememberUiseVoiceDiscardState(),
    composer: @Composable RowScope.() -> Unit,
) {
    var slide by remember { mutableStateOf(UiseVoiceSlide.None) }

    BackHandler(enabled = state.phase != UiseVoiceRecorderPhase.Idle) {
        var current = state
        if (current.phase == UiseVoiceRecorderPhase.Held) {
            onEvent(UiseVoiceRecorderEvent.Lock)
            current = current.reduce(UiseVoiceRecorderEvent.Lock)
        }
        discardState.request(current, onEvent)
    }

    Box(modifier) {
        VoiceComposerLayout(
            state = state,
            onEvent = onEvent,
            hasContent = hasContent,
            onSendText = onSendText,
            voiceAvailable = voiceAvailable,
            voiceEnabled = voiceEnabled,
            disabledReason = disabledReason,
            slide = slide,
            onSlide = { slide = it },
            composer = composer,
        )
        Announcement(state.phase)
    }
    DiscardQuestion(state, onEvent, discardState)
}

/** The composer without what belongs to a screen: Back, the question and the announcements. */
@Composable
internal fun VoiceComposerLayout(
    state: UiseVoiceRecorderState,
    onEvent: (UiseVoiceRecorderEvent) -> Unit,
    hasContent: Boolean,
    onSendText: () -> Unit,
    voiceAvailable: Boolean = true,
    voiceEnabled: Boolean = true,
    disabledReason: String? = null,
    slide: UiseVoiceSlide = UiseVoiceSlide.None,
    onSlide: (UiseVoiceSlide) -> Unit = {},
    composer: @Composable RowScope.() -> Unit,
) {
    val spacing = UiseTheme.spacing
    val motion = UiseTheme.motion
    val fade: AnimatedContentTransitionScope<UiseVoiceRecorderState>.() -> ContentTransform = {
        // Not clipped: the hints and the lock stand outside their rows.
        fadeIn(motion.medium()) togetherWith fadeOut(motion.short()) using SizeTransform(clip = false)
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = spacing.sm, vertical = spacing.xs)) {
        AnimatedContent(
            targetState = state,
            contentKey = { it.reviewing },
            transitionSpec = fade,
            label = "review card",
        ) { shown ->
            // What leaves keeps showing what it showed; what stays follows the state at once.
            val current = if (shown.reviewing == state.reviewing) state else shown
            UiseVoiceReviewCard(current, onEvent, Modifier.padding(bottom = spacing.xs))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            verticalAlignment = Alignment.Bottom,
        ) {
            AnimatedContent(
                targetState = state,
                modifier = Modifier.weight(1f),
                contentKey = { rowOf(it.phase) },
                transitionSpec = fade,
                contentAlignment = Alignment.BottomStart,
                label = "composer row",
            ) { shown ->
                val current = if (rowOf(shown.phase) == rowOf(state.phase)) state else shown
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    if (current.phase == UiseVoiceRecorderPhase.Idle) {
                        composer()
                    } else {
                        UiseVoiceRecorderRow(current, onEvent, Modifier.weight(1f), slide)
                    }
                }
            }
            Box {
                UiseVoiceEndButton(
                    state = state,
                    onEvent = onEvent,
                    hasContent = hasContent,
                    onSendText = onSendText,
                    voiceAvailable = voiceAvailable,
                    voiceEnabled = voiceEnabled,
                    disabledReason = disabledReason,
                    onSlide = onSlide,
                )
                if (state.phase == UiseVoiceRecorderPhase.Held) {
                    LockPill(slide.toLock, Modifier.align(Alignment.TopCenter))
                }
            }
        }
    }
}

private enum class RowContent { Composer, Held, Locked }

private fun rowOf(phase: UiseVoiceRecorderPhase) =
    when (phase) {
        UiseVoiceRecorderPhase.Idle -> RowContent.Composer
        UiseVoiceRecorderPhase.Held -> RowContent.Held
        UiseVoiceRecorderPhase.Pinned, UiseVoiceRecorderPhase.Paused, UiseVoiceRecorderPhase.Listening ->
            RowContent.Locked
    }

/** Where the finger slides to lock. It takes no room and floats above the microphone. */
@Composable
private fun LockPill(
    toLock: Float,
    modifier: Modifier = Modifier,
) {
    val spacing = UiseTheme.spacing
    val rise = if (UiseTheme.motion.enabled) 8.dp else 0.dp
    Surface(
        modifier =
            modifier
                .layout { measurable, constraints ->
                    val pill = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                    val gap = spacing.lg.roundToPx()
                    layout(0, 0) { pill.place(-pill.width / 2, -pill.height - gap) }
                }.clearAndSetSemantics {},
        shape = UiseTheme.shapes.extraLargeShape,
        color = UiseTheme.colors.surfaceContainerHigh,
        contentColor = UiseTheme.colors.onSurfaceVariant,
        shadowElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            UiseIcon(painterResource(UiseR.drawable.uise_ic_lock), null, Modifier.size(20.dp))
            UiseIcon(
                painterResource(UiseR.drawable.uise_ic_chevron_up),
                contentDescription = null,
                modifier =
                    Modifier
                        .size(20.dp)
                        .offset { IntOffset(0, -(rise.toPx() * toLock).roundToInt()) },
            )
        }
    }
}

/** Tells a screen reader what the recorder does, as it changes. */
@Composable
private fun Announcement(phase: UiseVoiceRecorderPhase) {
    var recorded by remember { mutableStateOf(false) }
    LaunchedEffect(phase) {
        if (phase != UiseVoiceRecorderPhase.Idle) recorded = true
    }
    val text =
        when (phase) {
            UiseVoiceRecorderPhase.Idle -> if (recorded) R.string.uise_voice_state_stopped else null
            UiseVoiceRecorderPhase.Held, UiseVoiceRecorderPhase.Pinned -> R.string.uise_voice_state_recording
            UiseVoiceRecorderPhase.Paused -> R.string.uise_voice_state_paused
            UiseVoiceRecorderPhase.Listening -> R.string.uise_voice_state_listening
        }?.let { stringResource(it) }.orEmpty()
    Box(
        Modifier.size(1.dp).semantics {
            liveRegion = LiveRegionMode.Polite
            contentDescription = text
        },
    )
}

@Composable
private fun DiscardQuestion(
    state: UiseVoiceRecorderState,
    onEvent: (UiseVoiceRecorderEvent) -> Unit,
    discardState: UiseVoiceDiscardState,
) {
    // The recording may end by other means while the question is up.
    LaunchedEffect(state.phase) {
        if (state.phase == UiseVoiceRecorderPhase.Idle) discardState.close()
    }
    if (!discardState.isAsking || state.phase == UiseVoiceRecorderPhase.Idle) return
    AlertDialog(
        onDismissRequest = { discardState.close() },
        title = { Text(stringResource(R.string.uise_voice_discard_title)) },
        confirmButton = {
            TextButton(
                onClick = {
                    discardState.close()
                    onEvent(UiseVoiceRecorderEvent.Cancel)
                },
            ) {
                Text(stringResource(R.string.uise_voice_discard), color = UiseTheme.colors.error)
            }
        },
        dismissButton = {
            TextButton(onClick = { discardState.close() }) { Text(stringResource(R.string.uise_voice_keep)) }
        },
    )
}

/**
 * A transparent cover for what is above the composer, usually the messages. While recording it takes every touch, so
 * that a second finger cannot scroll or open anything, and a tap on it leaves the recording through [discardState].
 * While the microphone is held a tap does nothing. While idle it is not there.
 *
 * Give it the size of what it covers, for example with `Modifier.matchParentSize()` in a box.
 */
@Composable
fun UiseVoiceRecorderScrim(
    state: UiseVoiceRecorderState,
    onEvent: (UiseVoiceRecorderEvent) -> Unit,
    discardState: UiseVoiceDiscardState,
    modifier: Modifier = Modifier,
) {
    if (state.phase == UiseVoiceRecorderPhase.Idle) return
    val currentState by rememberUpdatedState(state)
    val currentOnEvent by rememberUpdatedState(onEvent)
    Box(
        modifier.pointerInput(discardState) {
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                // A press that began over a held microphone does not count, even if the hold ends before it does.
                val held = currentState.phase == UiseVoiceRecorderPhase.Held
                var moved = false
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id }
                    // A release that arrives already consumed is how a cancelled gesture looks: not a tap.
                    val tapped = change != null && change.changedToUp()
                    val over = change == null || !change.pressed
                    if (change != null) {
                        if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                    }
                    event.changes.forEach { it.consume() }
                    if (over) {
                        if (tapped && !held && !moved) discardState.request(currentState, currentOnEvent)
                        break
                    }
                }
            }
        },
    )
}
