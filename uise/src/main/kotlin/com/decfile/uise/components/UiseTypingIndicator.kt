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

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.em
import com.decfile.uise.theme.UiseTheme
import kotlin.math.abs
import kotlin.math.max

/** Dots of the indicator, as on the desktop's typing indicator: 3 dots, a bump of 1.7 times the radius (1.5 on the desktop, a little more for a phone), 1 s a cycle. */
private const val DOT_COUNT = 3
private const val CYCLE_MILLIS = 1_000
private const val PEAK_SCALE = 1.7f

/** Sizes in em of the text beside the dots (the desktop's 1.5 px radius and 2 px gap at 13 px, rounded up for a phone). */
private const val RADIUS_EM = 0.14f
private const val GAP_EM = 0.16f
private const val HEIGHT_EM = 0.48f
private const val STRIDE_EM = 2 * RADIUS_EM + GAP_EM
private const val DOTS_WIDTH_EM = 2 * RADIUS_EM * PEAK_SCALE + (DOT_COUNT - 1) * STRIDE_EM
private const val DOTS_ID = "uise-typing-dots"

/**
 * How high dot [index] of [count] is lifted at [phase] (0 to 1, one cycle): 0 at rest, 1 at the peak of the bump.
 * A bump travels from the first dot to just past the last one, and the rest of the cycle is a pause, as on the desktop.
 */
internal fun typingDotBump(
    phase: Float,
    index: Int,
    count: Int = DOT_COUNT,
): Float {
    val distance = abs(phase * count - index)
    val linear = max(0f, 1f - distance)
    return linear * linear
}

/** The direction of the first letter that has one, or null for a text without letters. */
internal fun isRightToLeftText(text: String): Boolean? {
    text.codePoints().toArray().forEach {
        when (Character.getDirectionality(it)) {
            Character.DIRECTIONALITY_LEFT_TO_RIGHT -> return false
            Character.DIRECTIONALITY_RIGHT_TO_LEFT, Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> return true
        }
    }
    return null
}

/**
 * Three dots on a line, a bump of size running over them from the first to the last. It fills the box it is given,
 * which is sized for the dots by [UiseTypingIndicator]; a [phase] of 0 to 1 freezes the bump, which is how the
 * gallery shows it. The bump runs from the right when [rightToLeft]. Without one the bump runs, unless the person turned system animations off: then the dots stand still.
 */
@Composable
fun UiseTypingDots(
    color: Color,
    modifier: Modifier = Modifier,
    phase: Float? = null,
    rightToLeft: Boolean = LocalLayoutDirection.current == LayoutDirection.Rtl,
) {
    val running = phase == null && UiseTheme.motion.enabled
    val current =
        when {
            phase != null -> phase
            !running -> 1f
            else -> {
                val transition = rememberInfiniteTransition(label = "typing")
                val animated by
                    transition.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(tween(CYCLE_MILLIS, easing = LinearEasing), RepeatMode.Restart),
                        label = "typing",
                    )
                animated
            }
        }
    val mirrored = rightToLeft
    Canvas(modifier = modifier.fillMaxSize()) {
        val unit = size.height / HEIGHT_EM
        for (i in 0 until DOT_COUNT) {
            val radius = unit * RADIUS_EM * (1f + (PEAK_SCALE - 1f) * typingDotBump(current, i, DOT_COUNT))
            val fromStart = unit * (RADIUS_EM * PEAK_SCALE + i * STRIDE_EM)
            val x = if (mirrored) size.width - fromStart else fromStart
            // The dots stand on the line and grow up from it.
            drawCircle(color = color, radius = radius, center = Offset(x, size.height - radius))
        }
    }
}

/**
 * A line of [text] with the running dots before it, like "typing" in the chat list and under the name of a chat.
 * The dots are part of the text, so a second line starts under the first one's text and the end is cut with an
 * ellipsis; a screen reader hears [text] only.
 */
@Composable
fun UiseTypingIndicator(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    minLines: Int = 1,
    maxLines: Int = 1,
    phase: Float? = null,
) {
    val annotated =
        buildAnnotatedString {
            appendInlineContent(DOTS_ID, "\uFFFD")
            // A space, not room in the placeholder: it falls between the dots and the text in either direction.
            append(" ")
            append(text)
        }
    // The paragraph runs in the direction of the text, which is not always the one of the layout.
    val rtl = isRightToLeftText(text) ?: (LocalLayoutDirection.current == LayoutDirection.Rtl)
    val inline =
        InlineTextContent(
            Placeholder(
                width = DOTS_WIDTH_EM.em,
                height = HEIGHT_EM.em,
                placeholderVerticalAlign = PlaceholderVerticalAlign.AboveBaseline,
            ),
        ) { UiseTypingDots(color = color, phase = phase, rightToLeft = rtl) }
    Box(modifier = modifier.clearAndSetSemantics { this.text = AnnotatedString(text) }) {
        Text(
            text = annotated,
            inlineContent = mapOf(DOTS_ID to inline),
            style = style,
            color = color,
            minLines = minLines,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
