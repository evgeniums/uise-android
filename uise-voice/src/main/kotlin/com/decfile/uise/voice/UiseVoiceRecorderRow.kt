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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.theme.UiseTheme
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import com.decfile.uise.R as UiseR

/**
 * What takes the place of the composer's field while recording; the end button stands after it. Held: the time and
 * "Slide to cancel". Locked: delete, the time and pause. Paused and playing: delete, a field for a comment and resume;
 * the recording itself is in [UiseVoiceReviewCard] above. Shows nothing while idle.
 *
 * @param slide how far the held finger has slid, from [UiseVoiceEndButton].
 */
@Composable
fun UiseVoiceRecorderRow(
    state: UiseVoiceRecorderState,
    onEvent: (UiseVoiceRecorderEvent) -> Unit,
    modifier: Modifier = Modifier,
    slide: UiseVoiceSlide = UiseVoiceSlide.None,
) {
    if (state.phase == UiseVoiceRecorderPhase.Idle) return
    Row(
        modifier = modifier.heightIn(min = UiseVoiceRecorderDefaults.ButtonSize),
        horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.phase == UiseVoiceRecorderPhase.Held) {
            HeldContent(state, slide)
        } else {
            LockedContent(state, onEvent)
        }
    }
}

@Composable
private fun RowScope.HeldContent(
    state: UiseVoiceRecorderState,
    slide: UiseVoiceSlide,
) {
    RecordDot(recording = true, modifier = Modifier.padding(start = UiseTheme.spacing.md))
    RecordedTime(state)
    val travel = if (UiseTheme.motion.enabled) SlideHintTravel else 0.dp
    Row(
        modifier =
            Modifier
                .weight(1f)
                // At a large font the hint fills its room; sliding, it must not run over the time.
                .clipToBounds()
                .offset { IntOffset(-(travel.toPx() * slide.toCancel).roundToInt(), 0) }
                .alpha(1f - slide.toCancel)
                // It is for a finger on the button; a screen reader never holds it.
                .clearAndSetSemantics {},
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UiseIcon(
            painterResource(UiseR.drawable.uise_ic_chevron_left),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = UiseTheme.colors.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.uise_voice_slide_to_cancel),
            style = UiseTheme.typography.material.bodyMedium,
            color = UiseTheme.colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Locked, paused and playing. Delete, and the one button that pauses and resumes, stay the same controls through all of
 * them, so that a screen reader keeps its place on them.
 */
@Composable
private fun RowScope.LockedContent(
    state: UiseVoiceRecorderState,
    onEvent: (UiseVoiceRecorderEvent) -> Unit,
) {
    val recording = state.phase == UiseVoiceRecorderPhase.Pinned
    DeleteButton(onEvent)
    if (recording) {
        RecordDot(recording = true)
        RecordedTime(state)
        Box(Modifier.weight(1f))
    } else {
        CommentField(state.comment, { onEvent(UiseVoiceRecorderEvent.CommentChange(it)) }, Modifier.weight(1f))
    }
    RowButton(
        if (recording) UiseR.drawable.uise_ic_player_pause else UiseR.drawable.uise_ic_player_record,
        if (recording) R.string.uise_voice_pause else R.string.uise_voice_resume,
        enabled = state.phase != UiseVoiceRecorderPhase.Listening,
    ) {
        onEvent(if (recording) UiseVoiceRecorderEvent.Pause else UiseVoiceRecorderEvent.Resume)
    }
}

@Composable
private fun DeleteButton(onEvent: (UiseVoiceRecorderEvent) -> Unit) {
    RowButton(UiseR.drawable.uise_ic_trash, R.string.uise_voice_delete, tint = UiseTheme.colors.error) {
        onEvent(UiseVoiceRecorderEvent.Cancel)
    }
}

@Composable
private fun RowButton(
    icon: Int,
    description: Int,
    enabled: Boolean = true,
    tint: Color = UiseTheme.colors.onSurfaceVariant,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(UiseVoiceRecorderDefaults.ButtonSize),
        enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(contentColor = tint),
    ) {
        UiseIcon(painterResource(icon), contentDescription = stringResource(description))
    }
}

/** The time of a recording in progress. A screen reader reads it as a length, when asked; it is not announced. */
@Composable
private fun RecordedTime(state: UiseVoiceRecorderState) {
    val millis = VoiceTime.keptMillis(state)
    val seconds = (millis / 1000).toInt()
    val spoken = pluralStringResource(R.plurals.uise_voice_seconds, seconds, seconds)
    Text(
        text = VoiceTime.format(millis),
        style = timeStyle(),
        color = UiseTheme.colors.onSurface,
        maxLines = 1,
        modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
    )
}

/** Times keep their width while they count. */
@Composable
internal fun timeStyle() = UiseTheme.typography.material.bodyLarge.copy(fontFeatureSettings = "tnum")

/** Blinking red while recording, steady grey while paused. Steady red with animations off. */
@Composable
internal fun RecordDot(
    recording: Boolean,
    modifier: Modifier = Modifier,
) {
    val blinking = recording && UiseTheme.motion.enabled
    var lit by remember { mutableStateOf(true) }
    LaunchedEffect(blinking) {
        lit = true
        while (blinking) {
            delay(UiseVoiceRecorderDefaults.BLINK_MILLIS)
            lit = !lit
        }
    }
    val colors = UiseTheme.colors
    val color =
        when {
            !recording -> colors.outline
            lit -> colors.error
            else -> colors.error.copy(alpha = UiseVoiceRecorderDefaults.DOT_DIM_ALPHA)
        }
    Box(modifier.size(10.dp).background(color, CircleShape))
}

/** The comment of a paused recording, shaped as a composer's field, so that the keyboard opens under it. */
@Composable
private fun CommentField(
    comment: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = UiseTheme.colors
    val spacing = UiseTheme.spacing
    // What is typed reads in its own direction, whatever the screen's is.
    val style =
        UiseTheme.typography.material.bodyLarge
            .copy(color = colors.onSurface, textDirection = TextDirection.Content)
    BasicTextField(
        value = comment,
        onValueChange = onChange,
        modifier = modifier,
        textStyle = style,
        maxLines = 4,
        cursorBrush = SolidColor(colors.primary),
        decorationBox = { field ->
            Box(
                modifier =
                    Modifier
                        .background(colors.surfaceContainerHigh, RoundedCornerShape(24.dp))
                        .heightIn(min = UiseVoiceRecorderDefaults.ButtonSize)
                        .padding(horizontal = spacing.lg, vertical = spacing.sm),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (comment.isEmpty()) {
                    Text(
                        text = stringResource(R.string.uise_voice_comment),
                        style = style,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                field()
            }
        },
    )
}

private val SlideHintTravel = 48.dp
