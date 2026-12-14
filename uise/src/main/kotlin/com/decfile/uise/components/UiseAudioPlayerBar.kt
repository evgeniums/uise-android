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

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.decfile.uise.R
import com.decfile.uise.theme.UiseTheme
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.roundToLong

/**
 * What [UiseAudioPlayerBar] shows. The bar plays nothing: the caller keeps this up to date and acts on the events.
 *
 * @param title what plays. Cut at its end when it does not fit, or in its middle with [titleMiddleEllipsis].
 * @param titleTail what follows the title and is never cut, for example the day and time of a message.
 * @param titleClickable whether a tap on the title is reported.
 * @param durationMs 0 while it is not known: nothing can be seeked then.
 * @param waveform values of 0..255 of a recording, or null for a plain line.
 * @param loading the audio is not here yet; it plays when it is.
 * @param loadProgress 0..1 while [loading], or null when it is not known how far it is.
 * @param earpiece the sound goes to the earpiece and not to the speaker.
 */
@Immutable
data class UiseAudioPlayerState(
    val title: String,
    val titleTail: String? = null,
    val titleMiddleEllipsis: Boolean = false,
    val titleClickable: Boolean = true,
    val playing: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val waveform: List<Int>? = null,
    val speed: Float = 1f,
    val loading: Boolean = false,
    val loadProgress: Float? = null,
    val earpiece: Boolean = false,
)

/** What the user did with [UiseAudioPlayerBar]. */
sealed interface UiseAudioPlayerEvent {
    data object Play : UiseAudioPlayerEvent

    data object Pause : UiseAudioPlayerEvent

    /** Where the finger was let go. */
    data class Seek(val positionMs: Long) : UiseAudioPlayerEvent

    data class Speed(val speed: Float) : UiseAudioPlayerEvent

    /** Stop, and take the bar away. */
    data object Close : UiseAudioPlayerEvent

    data object TitleClick : UiseAudioPlayerEvent
}

/** Defaults of [UiseAudioPlayerBar]. */
object UiseAudioPlayerDefaults {
    val Speeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
    val MinHeight = 64.dp
}

private val PlaySize = 48.dp
private val RowHeight = 32.dp
private val ButtonWidth = 40.dp
private val EarpieceSize = 16.dp

/** A title that would get less than this many times its text size beside the tail takes the line for itself. */
private const val MIN_TITLE_EMS = 6
private const val UNKNOWN_TIME = "–:––"

/** A speed as a number, "1.5" or, where the language has a decimal comma, "1,5". */
internal fun formatSpeed(
    speed: Float,
    locale: Locale,
): String = DecimalFormat("0.##", DecimalFormatSymbols.getInstance(locale)).format(speed.toDouble())

/**
 * The player of what is playing, a bar of two rows: the title, the speed and close above; the position, the progress
 * and the duration below; play and pause before both.
 *
 * While the progress is dragged the position follows the finger and [UiseAudioPlayerState.positionMs] is not shown.
 *
 * @param windowInsets space above the content that the bar's background still covers; none by default, as the bar
 *   usually lies under a top bar.
 */
@Composable
fun UiseAudioPlayerBar(
    state: UiseAudioPlayerState,
    onEvent: (UiseAudioPlayerEvent) -> Unit,
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets = WindowInsets(0, 0, 0, 0),
) {
    val colors = UiseTheme.colors
    val spacing = UiseTheme.spacing
    Column(modifier = modifier.fillMaxWidth().background(colors.surfaceContainer)) {
        Row(
            modifier =
                Modifier
                    .windowInsetsPadding(windowInsets)
                    .heightIn(min = UiseAudioPlayerDefaults.MinHeight)
                    .padding(start = spacing.md, end = spacing.xs, top = spacing.xs, bottom = spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayButton(state, onEvent)
            Column(modifier = Modifier.weight(1f)) {
                TitleRow(state, onEvent)
                ProgressRow(state, onEvent)
            }
        }
        HorizontalDivider(color = colors.outlineVariant)
    }
}

@Composable
private fun PlayButton(
    state: UiseAudioPlayerState,
    onEvent: (UiseAudioPlayerEvent) -> Unit,
) {
    val colors = UiseTheme.colors
    val label =
        stringResource(
            when {
                state.loading -> R.string.uise_audio_player_loading
                state.playing -> R.string.uise_audio_player_pause
                else -> R.string.uise_audio_player_play
            },
        )
    Box(
        modifier =
            Modifier
                .size(PlaySize)
                .clip(CircleShape)
                .background(colors.primary)
                .clickable(enabled = !state.loading, role = Role.Button) {
                    onEvent(if (state.playing) UiseAudioPlayerEvent.Pause else UiseAudioPlayerEvent.Play)
                }.semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (state.loading) {
            val ring = Modifier.size(PlaySize)
            val progress = state.loadProgress
            if (progress == null) {
                CircularProgressIndicator(ring, color = colors.onPrimary, strokeWidth = 3.dp)
            } else {
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = ring,
                    color = colors.onPrimary,
                    trackColor = colors.primary,
                    strokeWidth = 3.dp,
                    gapSize = 0.dp,
                )
            }
        }
        val icon =
            if (state.playing || state.loading) R.drawable.uise_ic_player_pause else R.drawable.uise_ic_player_play
        UiseIcon(icon, contentDescription = null, tint = colors.onPrimary)
    }
}

@Composable
private fun TitleRow(
    state: UiseAudioPlayerState,
    onEvent: (UiseAudioPlayerEvent) -> Unit,
) {
    val colors = UiseTheme.colors
    val goTo = stringResource(R.string.uise_audio_player_title_action)
    val close = stringResource(R.string.uise_audio_player_close)
    Row(verticalAlignment = Alignment.CenterVertically) {
        val click =
            if (state.titleClickable) {
                Modifier.clickable(onClickLabel = goTo, role = Role.Button) { onEvent(UiseAudioPlayerEvent.TitleClick) }
            } else {
                Modifier.semantics(mergeDescendants = true) {}
            }
        Box(
            modifier = Modifier.weight(1f).heightIn(min = RowHeight).then(click),
            contentAlignment = Alignment.CenterStart,
        ) {
            Title(state)
        }
        SpeedButton(state.speed, onEvent)
        Box(
            modifier =
                Modifier
                    .size(width = ButtonWidth, height = RowHeight)
                    .clickable(role = Role.Button) { onEvent(UiseAudioPlayerEvent.Close) }
                    .semantics { contentDescription = close },
            contentAlignment = Alignment.Center,
        ) {
            UiseIcon(R.drawable.uise_ic_x, contentDescription = null, size = 20.dp, tint = colors.onSurfaceVariant)
        }
    }
}

/**
 * The earpiece mark, the title and its tail. They share a line while the title keeps a readable width; else the tail
 * goes under it, whole.
 */
@Composable
private fun Title(state: UiseAudioPlayerState) {
    val colors = UiseTheme.colors
    val style = UiseTheme.typography.material.titleSmall
    val titleStyle = style.directedByContent()
    val overflow = if (state.titleMiddleEllipsis) TextOverflow.MiddleEllipsis else TextOverflow.Ellipsis
    val joined = state.titleTail?.let { stringResource(R.string.uise_audio_player_title_tail, it) }
    val measurer = rememberTextMeasurer()
    BoxWithConstraints {
        val stacked =
            with(LocalDensity.current) {
                if (joined == null) {
                    false
                } else {
                    val mark = if (state.earpiece) (EarpieceSize + UiseTheme.spacing.xs).roundToPx() else 0
                    val room = constraints.maxWidth - mark
                    val title = measurer.measure(state.title, titleStyle).size.width
                    val tail = measurer.measure(joined, style).size.width
                    title + tail > room && room - tail < (style.fontSize * MIN_TITLE_EMS).roundToPx()
                }
            }
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.earpiece) {
                    UiseIcon(
                        R.drawable.uise_ic_ear,
                        contentDescription = stringResource(R.string.uise_audio_player_earpiece),
                        modifier = Modifier.padding(end = UiseTheme.spacing.xs),
                        size = EarpieceSize,
                        tint = colors.onSurfaceVariant,
                    )
                }
                Text(
                    text = state.title,
                    // The tail is measured first, so only the title gives way.
                    modifier = Modifier.weight(1f, fill = false),
                    style = titleStyle,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = overflow,
                )
                if (joined != null && !stacked) {
                    Text(joined, style = style, color = colors.onSurface, maxLines = 1)
                }
            }
            if (stacked) {
                Text(
                    text = state.titleTail.orEmpty(),
                    style = UiseTheme.typography.material.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SpeedButton(
    speed: Float,
    onEvent: (UiseAudioPlayerEvent) -> Unit,
) {
    val colors = UiseTheme.colors
    val locale = LocalConfiguration.current.locales[0]
    val name = stringResource(R.string.uise_audio_player_speed)
    val shown = stringResource(R.string.uise_audio_player_speed_value, formatSpeed(speed, locale))
    var open by remember { mutableStateOf(false) }
    Box {
        Box(
            modifier =
                Modifier
                    .widthIn(min = ButtonWidth)
                    .heightIn(min = RowHeight)
                    .clickable(role = Role.Button) { open = true }
                    .semantics {
                        contentDescription = name
                        stateDescription = shown
                    }.padding(horizontal = UiseTheme.spacing.xs),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                shown,
                // The button's state says it; as text too, a screen reader would read it twice.
                modifier = Modifier.clearAndSetSemantics {},
                style = UiseTheme.typography.material.labelLarge.leftToRight(),
                color = colors.primary,
                maxLines = 1,
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            UiseAudioPlayerDefaults.Speeds.forEach { value ->
                val current = value == speed
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(R.string.uise_audio_player_speed_value, formatSpeed(value, locale)),
                            style = UiseTheme.typography.material.bodyLarge.leftToRight(),
                        )
                    },
                    onClick = {
                        open = false
                        onEvent(UiseAudioPlayerEvent.Speed(value))
                    },
                    modifier =
                        Modifier.semantics {
                            role = Role.RadioButton
                            selected = current
                        },
                    trailingIcon = {
                        Box(Modifier.size(20.dp)) {
                            if (current) UiseIcon(R.drawable.uise_ic_check, contentDescription = null, size = 20.dp)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun ProgressRow(
    state: UiseAudioPlayerState,
    onEvent: (UiseAudioPlayerEvent) -> Unit,
) {
    val colors = UiseTheme.colors
    val style = UiseTheme.typography.material.bodySmall.tabular().leftToRight()
    // Both times hug the progress between them.
    val rightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl
    val beforeBar = if (rightToLeft) TextAlign.Left else TextAlign.Right
    val afterBar = if (rightToLeft) TextAlign.Right else TextAlign.Left
    var dragged by remember { mutableStateOf<Float?>(null) }
    val duration = state.durationMs.coerceAtLeast(0)
    val known = duration > 0
    val seekable = known && !state.loading
    val played = if (known) (state.positionMs.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val position = UiseAudioTime.format(dragged?.let { (it * duration).roundToLong() } ?: state.positionMs)
    val total = if (known) UiseAudioTime.format(duration) else UNKNOWN_TIME
    val width = rememberTimeWidth(if (known) total else position, style)
    val name = stringResource(R.string.uise_audio_player_position)
    val spoken = stringResource(R.string.uise_audio_player_position_of, position, total)
    Row(
        modifier = Modifier.padding(end = UiseTheme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            position,
            Modifier.widthIn(min = width),
            style = style,
            color = colors.onSurfaceVariant,
            textAlign = beforeBar,
            maxLines = 1,
        )
        UiseWaveformBar(
            waveform = state.waveform.orEmpty(),
            progress = played,
            modifier = Modifier.weight(1f).height(RowHeight).semantics { stateDescription = spoken },
            style = if (state.waveform == null) UiseWaveformStyle.Line else UiseWaveformStyle.Bars,
            onSeek = if (seekable) ({ dragged = it }) else null,
            onSeekFinished =
                if (seekable) {
                    {
                        dragged = null
                        onEvent(UiseAudioPlayerEvent.Seek((it * duration).roundToLong()))
                    }
                } else {
                    null
                },
            colors = UiseWaveformBarDefaults.colors(background = colors.surfaceContainer),
            contentDescription = name,
        )
        Text(
            total,
            Modifier.widthIn(min = width),
            style = style,
            color = colors.onSurfaceVariant,
            textAlign = afterBar,
            maxLines = 1,
        )
    }
}
