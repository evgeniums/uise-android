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

// A stand-in with the public signature of the full waveform bar, which replaces this whole file. It draws the bars and
// the line and seeks by tap and by horizontal drag. It takes the crop parameters and ignores them.

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.decfile.uise.R
import com.decfile.uise.theme.UiseTheme

/** How [UiseWaveformBar] is drawn. */
enum class UiseWaveformStyle {
    /** A bar per value of the waveform, as in a voice message. */
    Bars,

    /** A thin track with a knob, for audio that has no waveform. */
    Line,
}

/** The part of a recording that is kept, as fractions of the whole: 0 ≤ [start] ≤ [end] ≤ 1. */
@Immutable
data class UiseCropRange(
    val start: Float,
    val end: Float,
) {
    companion object {
        /** Nothing cut off. */
        val Full = UiseCropRange(0f, 1f)
    }
}

/** The colours of [UiseWaveformBar]. */
@Immutable
data class UiseWaveformBarColors(
    val heard: Color,
    val unheard: Color,
    val handle: Color,
)

/** Defaults of [UiseWaveformBar]. */
object UiseWaveformBarDefaults {
    val BarWidth = 2.dp
    val BarSpacing = 1.5.dp
    val MinBarHeight = 3.dp
    val Height = 32.dp
    val TouchTarget = 48.dp
    val MinWidth = 96.dp
    val HandleWidth = 4.dp
    val TrackHeight = 3.dp
    val KnobRadius = 5.dp
    val PlayheadWidth = 1.dp
    const val OUTSIDE_ALPHA = 0.35f
    const val UNHEARD_MIX = 0.7f
    const val MINIMUM_CROP = 0.05f

    /** @param background what the bar lies on; the unheard colour is mixed from it and [heard]. */
    @Composable
    fun colors(
        heard: Color = UiseTheme.colors.primary,
        background: Color = UiseTheme.colors.surface,
    ): UiseWaveformBarColors = UiseWaveformBarColors(heard, lerp(background, heard, UNHEARD_MIX), heard)
}

/**
 * The waveform of a recording, or a plain line, showing how far it has played. It can be tapped and dragged to seek.
 * Right to left it is mirrored. A vertical drag is left to whatever scrolls around the bar.
 */
@Composable
fun UiseWaveformBar(
    waveform: List<Int>,
    progress: Float,
    modifier: Modifier = Modifier,
    style: UiseWaveformStyle = UiseWaveformStyle.Bars,
    onSeek: ((Float) -> Unit)? = null,
    onSeekFinished: ((Float) -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") crop: UiseCropRange? = null,
    @Suppress("UNUSED_PARAMETER") minimumCrop: Float = UiseWaveformBarDefaults.MINIMUM_CROP,
    @Suppress("UNUSED_PARAMETER") onCropChange: ((UiseCropRange) -> Unit)? = null,
    colors: UiseWaveformBarColors = UiseWaveformBarDefaults.colors(),
    @Suppress("UNUSED_PARAMETER") cropStateDescription: ((Float) -> String)? = null,
    contentDescription: String? = null,
) {
    val rightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl
    val seekable = onSeek != null || onSeekFinished != null
    var dragged by remember { mutableStateOf<Float?>(null) }
    val shown = (dragged ?: progress).coerceIn(0f, 1f)
    val currentSeek by rememberUpdatedState(onSeek)
    val currentSeekFinished by rememberUpdatedState(onSeekFinished)
    val description = contentDescription ?: stringResource(R.string.uise_waveform)

    val gestures =
        if (!seekable) {
            Modifier
        } else {
            Modifier.pointerInput(rightToLeft) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var last = 0f

                    fun seek(x: Float) {
                        val logical = if (rightToLeft) size.width - x else x
                        last = (logical / size.width).coerceIn(0f, 1f)
                        dragged = last
                        currentSeek?.invoke(last)
                    }

                    val started = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                    if (started != null) {
                        try {
                            seek(started.position.x)
                            horizontalDrag(started.id) { change ->
                                change.consume()
                                seek(change.position.x)
                            }
                            currentSeekFinished?.invoke(last)
                        } finally {
                            dragged = null
                        }
                    } else {
                        val up = currentEvent.changes.firstOrNull { it.id == down.id }
                        // A press held long enough to be a long press is not a tap: what is around the bar takes it.
                        val tapped =
                            up != null &&
                                up.changedToUp() &&
                                up.uptimeMillis - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis &&
                                (up.position - down.position).getDistance() <= viewConfiguration.touchSlop
                        if (tapped) {
                            up.consume()
                            seek(down.position.x)
                            currentSeekFinished?.invoke(last)
                            dragged = null
                        }
                    }
                }
            }
        }

    Box(
        modifier =
            modifier
                .defaultMinSize(
                    minWidth = UiseWaveformBarDefaults.MinWidth,
                    minHeight =
                        if (seekable) UiseWaveformBarDefaults.TouchTarget else UiseWaveformBarDefaults.Height,
                ).semantics {
                    this.contentDescription = description
                    progressBarRangeInfo = ProgressBarRangeInfo(shown, 0f..1f)
                    if (seekable) {
                        setProgress { value ->
                            val to = value.coerceIn(0f, 1f)
                            currentSeek?.invoke(to)
                            currentSeekFinished?.invoke(to)
                            true
                        }
                    }
                }.then(gestures)
                .drawBehind {
                    val height = minOf(size.height, UiseWaveformBarDefaults.Height.toPx())
                    val top = (size.height - height) / 2
                    when (style) {
                        UiseWaveformStyle.Bars -> drawBars(waveform, shown, colors, top, height, rightToLeft)
                        UiseWaveformStyle.Line -> drawLine(shown, seekable, colors, rightToLeft)
                    }
                },
    )
}

private fun DrawScope.drawBars(
    waveform: List<Int>,
    progress: Float,
    colors: UiseWaveformBarColors,
    top: Float,
    height: Float,
    rightToLeft: Boolean,
) {
    val barWidth = UiseWaveformBarDefaults.BarWidth.toPx()
    val spacing = UiseWaveformBarDefaults.BarSpacing.toPx()
    val fit = ((size.width + spacing) / (barWidth + spacing)).toInt().coerceAtLeast(1)
    val count = if (waveform.isEmpty()) fit else minOf(fit, waveform.size)
    val step = size.width / count
    val width = minOf(barWidth, step)
    val minimum = minOf(UiseWaveformBarDefaults.MinBarHeight.toPx(), height)
    for (i in 0 until count) {
        var peak = 0
        if (waveform.isNotEmpty()) {
            val begin = i * waveform.size / count
            val end = ((i + 1) * waveform.size / count).coerceAtLeast(begin + 1)
            for (j in begin until end) peak = maxOf(peak, waveform[j])
        }
        val barHeight = minimum + (height - minimum) * peak.coerceIn(0, 255) / 255f
        val x = i * step + (step - width) / 2
        drawRoundRect(
            color = if ((i + 0.5f) / count <= progress) colors.heard else colors.unheard,
            topLeft = Offset(if (rightToLeft) size.width - x - width else x, top + (height - barHeight) / 2),
            size = Size(width, barHeight),
            cornerRadius = CornerRadius(width / 2),
        )
    }
}

private fun DrawScope.drawLine(
    progress: Float,
    seekable: Boolean,
    colors: UiseWaveformBarColors,
    rightToLeft: Boolean,
) {
    val thickness = UiseWaveformBarDefaults.TrackHeight.toPx()
    val round = CornerRadius(thickness / 2)
    val y = (size.height - thickness) / 2
    val played = size.width * progress
    drawRoundRect(colors.unheard, Offset(0f, y), Size(size.width, thickness), round)
    drawRoundRect(colors.heard, Offset(if (rightToLeft) size.width - played else 0f, y), Size(played, thickness), round)
    if (seekable) {
        val x = if (rightToLeft) size.width - played else played
        drawCircle(colors.heard, UiseWaveformBarDefaults.KnobRadius.toPx(), Offset(x, size.height / 2))
    }
}
