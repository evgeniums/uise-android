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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.decfile.uise.R
import com.decfile.uise.theme.UiseTheme

/** Defaults of [UiseLetterIndex]. */
object UiseLetterIndexDefaults {
    /** Width of the column of letters. */
    val LetterWidth = 24.dp

    /** Width that reacts to touches; the letters are at its end. */
    val TouchWidth = 48.dp
}

private const val SKIPPED = "•"

/**
 * A column of letters for jumping through a sorted list, to be laid over the end edge of the list.
 * A tap or a vertical drag picks a letter. When the height cannot hold every letter, some are shown as dots;
 * dragging still reaches all of them. Screen readers get every letter as a button.
 *
 * @param letters in the order of the list.
 * @param onSelect called each time the finger reaches another letter.
 * @param selected the letter of the place the list is at, highlighted.
 */
@Composable
fun UiseLetterIndex(
    letters: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    selected: String? = null,
) {
    val colors = UiseTheme.colors
    val style = UiseTheme.typography.material.labelSmall
    val slotHeight = with(LocalDensity.current) { style.lineHeight.toDp() }
    val haptics = LocalHapticFeedback.current
    val currentOnSelect by rememberUpdatedState(onSelect)
    val description = stringResource(R.string.uise_letter_index)

    BoxWithConstraints(modifier = modifier) {
        val fit = if (constraints.hasBoundedHeight) (maxHeight / slotHeight).toInt() else letters.size
        val slots = indexSlots(letters.size, fit)
        Box(
            modifier =
                Modifier
                    .width(UiseLetterIndexDefaults.TouchWidth)
                    .height(slotHeight * slots.size)
                    .semantics {
                        contentDescription = description
                        isTraversalGroup = true
                    }.pointerInput(letters) {
                        awaitEachGesture {
                            var last = -1

                            fun pick(y: Float) {
                                val index = letterIndexAt(y, size.height.toFloat(), letters.size)
                                if (index >= 0 && index != last) {
                                    last = index
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentOnSelect(letters[index])
                                }
                            }
                            val down = awaitFirstDown()
                            // Consumed, so that the list underneath does not scroll with the drag.
                            down.consume()
                            pick(down.position.y)
                            do {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                                if (change != null && change.pressed) {
                                    change.consume()
                                    pick(change.position.y)
                                }
                            } while (change != null && change.pressed)
                        }
                    },
        ) {
            Column(modifier = Modifier.align(Alignment.TopEnd).width(UiseLetterIndexDefaults.LetterWidth)) {
                slots.forEach { slot ->
                    val letter = slot?.let { letters[it] }
                    val highlighted = letter != null && letter == selected
                    Box(
                        modifier = Modifier.fillMaxWidth().height(slotHeight).clearAndSetSemantics {},
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = letter ?: SKIPPED,
                            style = style,
                            color = if (highlighted) colors.primary else colors.onSurfaceVariant,
                            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
            // For screen readers only: every letter, including those shown as dots. Nothing here takes touches.
            Column(modifier = Modifier.matchParentSize()) {
                letters.forEach { letter ->
                    Box(
                        modifier =
                            Modifier.fillMaxWidth().weight(1f).semantics {
                                contentDescription = letter
                                role = Role.Button
                                onClick {
                                    currentOnSelect(letter)
                                    true
                                }
                            },
                    )
                }
            }
        }
    }
}

/** The letter at height [y] of a column of [height] with [count] letters, or -1 when there is nothing to pick. */
internal fun letterIndexAt(y: Float, height: Float, count: Int): Int {
    if (count <= 0 || height <= 0f) {
        return -1
    }
    return (y / height * count).toInt().coerceIn(0, count - 1)
}

/**
 * What to draw in a column that has room for [fit] rows: indexes of letters, and null for a dot that stands for
 * the letters skipped. The first and the last letter are kept.
 */
internal fun indexSlots(count: Int, fit: Int): List<Int?> {
    if (count <= 0) {
        return emptyList()
    }
    if (fit >= count) {
        return List(count) { it }
    }
    // Letters and dots alternate, starting and ending with a letter.
    val shown = ((fit + 1) / 2).coerceAtLeast(1)
    if (shown == 1) {
        return listOf(0)
    }
    return List(shown * 2 - 1) { row -> if (row % 2 == 0) row / 2 * (count - 1) / (shown - 1) else null }
}
