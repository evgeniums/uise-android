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

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.drawscope.scale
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
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.decfile.uise.R
import com.decfile.uise.theme.UiseTheme
import kotlin.math.roundToInt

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

/**
 * The colours of [UiseWaveformBar].
 *
 * @param heard what has been played, the knob and the playhead.
 * @param unheard what has not been played yet, and the track of the line style.
 * @param handle the crop handles.
 */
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

    /** Height of what is drawn. A bar that reacts to touches is [TouchTarget] high and draws in the middle of it. */
    val Height = 32.dp
    val TouchTarget = 48.dp
    val MinWidth = 96.dp
    val HandleWidth = 4.dp
    val TrackHeight = 3.dp
    val KnobRadius = 5.dp
    val PlayheadWidth = 1.dp

    /** Opacity of what lies outside the crop range. */
    const val OUTSIDE_ALPHA = 0.35f

    /** How much of the heard colour the unheard one holds, over the background. */
    const val UNHEARD_MIX = 0.72f

    const val MINIMUM_CROP = 0.05f

    /** @param background what the bar lies on; the unheard colour is mixed from it and [heard]. */
    @Composable
    fun colors(
        heard: Color = UiseTheme.colors.primary,
        background: Color = UiseTheme.colors.surface,
    ): UiseWaveformBarColors = waveformBarColors(heard, background)
}

internal fun waveformBarColors(
    heard: Color,
    background: Color,
): UiseWaveformBarColors =
    UiseWaveformBarColors(
        heard = heard,
        unheard = lerp(background, heard, UiseWaveformBarDefaults.UNHEARD_MIX),
        handle = heard,
    )

/**
 * The waveform of a recording, or a plain line, showing how far it has played. It can be tapped and dragged to seek
 * and, with [crop], has two handles that cut the part to keep. It knows nothing about audio: the caller gives the
 * waveform and the position and hears what the user did. Positions are fractions of the whole, never times.
 * Right to left it is mirrored.
 *
 * A tap seeks, and so does a horizontal drag; a vertical drag is left to whatever scrolls around the bar, and a long
 * press to whatever handles it there.
 *
 * @param waveform values of 0..255, in any number. More values than bars are merged by their maximum; an empty list
 *   draws flat bars, so the bar has its shape before the data arrives.
 * @param progress 0..1. Not followed while the user drags.
 * @param onSeek called as the finger moves. Together with [onSeekFinished], null makes the bar unseekable.
 * @param onSeekFinished called once, where the finger was let go.
 * @param crop the part that is kept. Null shows no handles. Seeking stays inside it.
 * @param minimumCrop the smallest range the handles allow, at most 0.5.
 * @param onCropChange a handle was moved. The caller passes the range back through [crop].
 * @param cropStateDescription what a screen reader says for a handle at a fraction, for example a time.
 * @param contentDescription what a screen reader says for the bar.
 */
@Composable
fun UiseWaveformBar(
    waveform: List<Int>,
    progress: Float,
    modifier: Modifier = Modifier,
    style: UiseWaveformStyle = UiseWaveformStyle.Bars,
    onSeek: ((Float) -> Unit)? = null,
    onSeekFinished: ((Float) -> Unit)? = null,
    crop: UiseCropRange? = null,
    minimumCrop: Float = UiseWaveformBarDefaults.MINIMUM_CROP,
    onCropChange: ((UiseCropRange) -> Unit)? = null,
    colors: UiseWaveformBarColors = UiseWaveformBarDefaults.colors(),
    cropStateDescription: ((Float) -> String)? = null,
    contentDescription: String? = null,
) {
    val rightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl
    val seekable = onSeek != null || onSeekFinished != null
    val croppable = crop != null && onCropChange != null
    val kept = crop?.let { WaveformGeometry.clampCrop(it.start, it.end, minimumCrop) }

    var dragged by remember { mutableStateOf<Float?>(null) }
    val shown = (dragged ?: progress).coerceIn(0f, 1f)

    val currentCrop by rememberUpdatedState(kept)
    val currentMinimum by rememberUpdatedState(minimumCrop)
    val currentSeek by rememberUpdatedState(onSeek)
    val currentSeekFinished by rememberUpdatedState(onSeekFinished)
    val currentCropChange by rememberUpdatedState(onCropChange)

    val description = contentDescription ?: stringResource(R.string.uise_waveform)
    val startName = stringResource(R.string.uise_waveform_crop_start)
    val endName = stringResource(R.string.uise_waveform_crop_end)

    val interactive = seekable || croppable
    val gestures =
        if (!interactive) {
            Modifier
        } else {
            Modifier.pointerInput(rightToLeft, seekable, croppable) {
                val margin = if (croppable) UiseWaveformBarDefaults.HandleWidth.toPx() else 0f
                val touch = UiseWaveformBarDefaults.TouchTarget.toPx()

                fun logical(x: Float) = if (rightToLeft) size.width - x else x

                awaitEachGesture {
                    val down = awaitFirstDown()
                    val width = size.width.toFloat()
                    val downX = logical(down.position.x)
                    val range = currentCrop
                    val handle =
                        if (croppable && range != null) {
                            WaveformGeometry.handleAt(downX, range, width, margin, touch)
                        } else {
                            null
                        }
                    if (handle != null && range != null) {
                        down.consume()
                        // Where it was grabbed, so that it does not jump to the finger on the first move.
                        val edge = if (handle == CropHandle.Start) range.start else range.end
                        val grab = downX - WaveformGeometry.xOf(edge, width, margin)
                        var last: UiseCropRange = range
                        horizontalDrag(down.id) { change ->
                            change.consume()
                            val to = WaveformGeometry.fractionAt(logical(change.position.x) - grab, width, margin)
                            val next = WaveformGeometry.moveHandle(currentCrop ?: last, handle, to, currentMinimum)
                            if (next != last) {
                                last = next
                                currentCropChange?.invoke(next)
                            }
                        }
                    } else if (seekable) {
                        var last = 0f

                        fun seek(x: Float) {
                            val at = WaveformGeometry.fractionAt(logical(x), width, margin)
                            last = WaveformGeometry.seekTarget(at, currentCrop)
                            dragged = last
                            currentSeek?.invoke(last)
                        }

                        val started =
                            awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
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
                            // A press held as long as a long press is not a tap: it belongs to whatever handles
                            // long presses around the bar.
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
        }

    BoxWithConstraints(
        modifier =
            modifier
                .defaultMinSize(
                    minWidth = UiseWaveformBarDefaults.MinWidth,
                    minHeight =
                        if (interactive) UiseWaveformBarDefaults.TouchTarget else UiseWaveformBarDefaults.Height,
                ).semantics {
                    this.contentDescription = description
                    progressBarRangeInfo = ProgressBarRangeInfo(shown, 0f..1f)
                    if (seekable) {
                        setProgress { value ->
                            val to = WaveformGeometry.seekTarget(value, currentCrop)
                            currentSeek?.invoke(to)
                            currentSeekFinished?.invoke(to)
                            true
                        }
                    }
                }.then(gestures)
                .drawBehind {
                    drawWaveform(waveform, shown, style, seekable, kept, colors, rightToLeft)
                },
        propagateMinConstraints = true,
    ) {
        Box(Modifier) {
            if (croppable && kept != null) {
                CropHandle.entries.forEach { handle ->
                    val value = if (handle == CropHandle.Start) kept.start else kept.end
                    val name = if (handle == CropHandle.Start) startName else endName
                    val spoken = cropStateDescription?.invoke(value)
                    Box(
                        modifier =
                            Modifier
                                .offset {
                                    val margin = UiseWaveformBarDefaults.HandleWidth.toPx()
                                    val width = this@BoxWithConstraints.constraints.maxWidth.toFloat()
                                    val half = UiseWaveformBarDefaults.TouchTarget.toPx() / 2
                                    val side = if (handle == CropHandle.Start) -margin / 2 else margin / 2
                                    val center = WaveformGeometry.xOf(value, width, margin) + side
                                    val logical = center.coerceIn(half, maxOf(half, width - half)) - half
                                    // offset() mirrors by itself right to left.
                                    IntOffset(logical.roundToInt(), 0)
                                }.size(UiseWaveformBarDefaults.TouchTarget)
                                .semantics {
                                    this.contentDescription = name
                                    if (spoken != null) stateDescription = spoken
                                    progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f)
                                    setProgress { to ->
                                        val range = currentCrop ?: return@setProgress false
                                        val next = WaveformGeometry.moveHandle(range, handle, to, currentMinimum)
                                        if (next != range) currentCropChange?.invoke(next)
                                        next != range
                                    }
                                },
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawWaveform(
    waveform: List<Int>,
    progress: Float,
    style: UiseWaveformStyle,
    seekable: Boolean,
    crop: UiseCropRange?,
    colors: UiseWaveformBarColors,
    rightToLeft: Boolean,
) {
    scale(scaleX = if (rightToLeft) -1f else 1f, scaleY = 1f) {
        val margin = if (crop != null) UiseWaveformBarDefaults.HandleWidth.toPx() else 0f
        val height = minOf(size.height, UiseWaveformBarDefaults.Height.toPx())
        val top = (size.height - height) / 2
        when (style) {
            UiseWaveformStyle.Bars -> drawBars(waveform, progress, seekable, crop, colors, margin, top, height)
            UiseWaveformStyle.Line -> drawLine(progress, seekable, crop, colors, margin)
        }
        if (crop != null) {
            val handle = UiseWaveformBarDefaults.HandleWidth.toPx()
            val starts =
                listOf(
                    WaveformGeometry.xOf(crop.start, size.width, margin) - handle,
                    WaveformGeometry.xOf(crop.end, size.width, margin),
                )
            starts.forEach { x ->
                drawRoundRect(colors.handle, Offset(x, top), Size(handle, height), CornerRadius(handle / 2))
            }
        }
    }
}

private fun DrawScope.drawBars(
    waveform: List<Int>,
    progress: Float,
    seekable: Boolean,
    crop: UiseCropRange?,
    colors: UiseWaveformBarColors,
    margin: Float,
    top: Float,
    height: Float,
) {
    val barWidth = UiseWaveformBarDefaults.BarWidth.toPx()
    val spacing = UiseWaveformBarDefaults.BarSpacing.toPx()
    val count = WaveformGeometry.barCount(size.width, margin, barWidth, spacing, waveform.size)
    val levels = WaveformGeometry.levels(waveform, count)
    val step = (size.width - 2 * margin) / count
    val width = minOf(barWidth, step)
    val minimum = minOf(UiseWaveformBarDefaults.MinBarHeight.toPx(), height)
    for (i in 0 until count) {
        val barHeight = minimum + (height - minimum) * levels[i]
        val center = (i + 0.5f) / count
        val outside = crop != null && (center < crop.start || center > crop.end)
        drawRoundRect(
            color = if (center <= progress) colors.heard else colors.unheard,
            topLeft = Offset(margin + i * step + (step - width) / 2, top + (height - barHeight) / 2),
            size = Size(width, barHeight),
            cornerRadius = CornerRadius(width / 2),
            alpha = if (outside) UiseWaveformBarDefaults.OUTSIDE_ALPHA else 1f,
        )
    }
    // A thin playhead, so that the exact position reads even between two bars.
    if (seekable && progress > 0f && progress < 1f) {
        val line = UiseWaveformBarDefaults.PlayheadWidth.toPx()
        val x = WaveformGeometry.xOf(progress, size.width, margin)
        drawRect(colors.heard, Offset(x - line / 2, top), Size(line, height))
    }
}

private fun DrawScope.drawLine(
    progress: Float,
    seekable: Boolean,
    crop: UiseCropRange?,
    colors: UiseWaveformBarColors,
    margin: Float,
) {
    val thickness = UiseWaveformBarDefaults.TrackHeight.toPx()
    val round = CornerRadius(thickness / 2)
    val y = (size.height - thickness) / 2
    val inner = size.width - 2 * margin
    val played = WaveformGeometry.xOf(progress, size.width, margin)
    drawRoundRect(colors.unheard, Offset(margin, y), Size(inner, thickness), round)
    drawRoundRect(
        color = colors.heard,
        topLeft = Offset(margin, y),
        size = Size(inner * progress, thickness),
        cornerRadius = round,
        alpha = if (crop != null) UiseWaveformBarDefaults.OUTSIDE_ALPHA else 1f,
    )
    if (crop != null) {
        val from = WaveformGeometry.xOf(crop.start, size.width, margin)
        val to = minOf(played, WaveformGeometry.xOf(crop.end, size.width, margin))
        if (to > from) drawRect(colors.heard, Offset(from, y), Size(to - from, thickness))
    }
    if (seekable) {
        drawCircle(colors.heard, UiseWaveformBarDefaults.KnobRadius.toPx(), Offset(played, size.height / 2))
    }
}
