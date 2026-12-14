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

package com.decfile.uise.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseTheme
import com.decfile.uise.voice.UiseVoiceComposer
import com.decfile.uise.voice.UiseVoiceRecorderEvent
import com.decfile.uise.voice.UiseVoiceRecorderPhase
import com.decfile.uise.voice.UiseVoiceRecorderScrim
import com.decfile.uise.voice.UiseVoiceRecorderState
import com.decfile.uise.voice.rememberUiseVoiceDiscardState
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private const val TICK_MILLIS = 100L
private const val PLAYBACK_TICK_MILLIS = 50L
private const val SHORTEST_MILLIS = 1000L

private val RecordedWaveform: List<Int> =
    List(100) { i -> (30 + 200 * abs(sin(i * 0.29) * cos(i * 0.07))).toInt() + i * 37 % 23 }

/**
 * A chat with a recorder that records nothing: it counts time, gives a canned waveform at a pause and moves the
 * playback position. It drives the components only through what they publish.
 */
@Composable
internal fun VoiceRecorderScreen() {
    var state by rememberSaveable(stateSaver = UiseVoiceRecorderState.Saver) {
        mutableStateOf(UiseVoiceRecorderState())
    }
    var text by rememberSaveable { mutableStateOf("") }
    var voiceAvailable by rememberSaveable { mutableStateOf(true) }
    var voiceEnabled by rememberSaveable { mutableStateOf(true) }
    // Newest first, as the list is laid out from the bottom.
    var messages by rememberSaveable {
        mutableStateOf(List(12) { "Message ${12 - it}" })
    }
    val discard = rememberUiseVoiceDiscardState()

    fun onEvent(event: UiseVoiceRecorderEvent) {
        var next = state.reduce(event)
        if (next == state) return
        when (event) {
            is UiseVoiceRecorderEvent.Send ->
                if (state.elapsedMs < SHORTEST_MILLIS) {
                    next = next.copy(tooShort = true)
                } else {
                    val kept = ((event.crop.end - event.crop.start) * state.elapsedMs).toLong()
                    val line = "Voice message, ${seconds(kept)}"
                    messages = listOf(if (event.comment.isBlank()) line else "$line\n${event.comment}") + messages
                }

            UiseVoiceRecorderEvent.Pause -> next = next.copy(waveform = RecordedWaveform)

            else -> Unit
        }
        state = next
    }

    val recording = state.phase == UiseVoiceRecorderPhase.Held || state.phase == UiseVoiceRecorderPhase.Pinned
    LaunchedEffect(recording) {
        while (recording) {
            delay(TICK_MILLIS)
            state = state.copy(elapsedMs = state.elapsedMs + TICK_MILLIS)
        }
    }

    // Playback runs through the kept part and stops at its end.
    val listening = state.phase == UiseVoiceRecorderPhase.Listening
    LaunchedEffect(listening) {
        while (listening) {
            val from = (state.crop.start * state.elapsedMs).toLong()
            val to = (state.crop.end * state.elapsedMs).toLong()
            if (state.playbackMs < from || state.playbackMs >= to) state = state.copy(playbackMs = from)
            delay(PLAYBACK_TICK_MILLIS)
            val position = state.playbackMs + PLAYBACK_TICK_MILLIS
            state = state.copy(playbackMs = minOf(position, to))
            if (position >= to) onEvent(UiseVoiceRecorderEvent.StopListening)
        }
    }

    val spacing = UiseTheme.spacing
    val colors = UiseTheme.colors
    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = spacing.lg)) {
            SwitchRow("Voice messages exist", voiceAvailable) { voiceAvailable = it }
            SwitchRow("Recording allowed", voiceEnabled) { voiceEnabled = it }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth().background(colors.chatBackground)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                reverseLayout = true,
                contentPadding = PaddingValues(spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                items(messages) { message ->
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        Text(
                            text = message,
                            color = colors.onBubble,
                            modifier =
                                Modifier
                                    .widthIn(max = 280.dp)
                                    .background(colors.bubbleOutgoing, UiseTheme.shapes.largeShape)
                                    .padding(horizontal = spacing.md, vertical = spacing.sm),
                        )
                    }
                }
            }
            UiseVoiceRecorderScrim(state, ::onEvent, discard, Modifier.matchParentSize())
        }
        UiseVoiceComposer(
            state = state,
            onEvent = ::onEvent,
            hasContent = text.isNotBlank(),
            onSendText = {
                messages = listOf(text.trim()) + messages
                text = ""
            },
            voiceAvailable = voiceAvailable,
            voiceEnabled = voiceEnabled,
            disabledReason = "Not during a call",
            discardState = discard,
        ) {
            val style = UiseTheme.typography.material.bodyLarge.copy(color = colors.onSurface)
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.weight(1f),
                textStyle = style,
                maxLines = 4,
                cursorBrush = SolidColor(colors.primary),
                decorationBox = { field ->
                    Row(
                        modifier =
                            Modifier
                                .background(colors.surfaceContainerHigh, RoundedCornerShape(24.dp))
                                .heightIn(min = 48.dp)
                                .padding(horizontal = spacing.lg, vertical = spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box {
                            if (text.isEmpty()) Text("Message", style = style, color = colors.onSurfaceVariant)
                            field()
                        }
                    }
                },
            )
        }
    }
}

private fun seconds(millis: Long) = String.format(Locale.getDefault(), "%.1f s", millis / 1000f)
