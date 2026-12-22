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

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import com.decfile.uise.theme.UiseTheme

/**
 * A one-line [title] followed by a quieter [note] on the same line: "Alex Rivera · For work".
 *
 * Both parts stay visible when the line is too short: the title is cut with an ellipsis first, but never below its share of the
 * line (see [noteShare]), so a long note cannot push the title out and a long title cannot push the note out. A blank [note]
 * draws the title alone. A screen reader reads one node, "title, note".
 *
 * The view is as wide as its text, no wider, so that a mark can follow it in a row.
 *
 * @param noteColor the colour of the note; the secondary text colour when unspecified.
 */
@Composable
fun UiseTitleWithNote(
    title: String,
    note: String,
    style: TextStyle,
    titleColor: Color,
    modifier: Modifier = Modifier,
    noteColor: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
) {
    val directed = style.directedByContent()
    if (note.isBlank()) {
        Text(
            text = title,
            style = directed,
            color = titleColor,
            fontWeight = fontWeight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier,
        )
        return
    }
    Layout(
        content = {
            Text(
                text = title,
                style = directed,
                color = titleColor,
                fontWeight = fontWeight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$SEPARATOR${note.trim()}",
                style = directed,
                color = noteColor.takeOrElse { UiseTheme.colors.onSurfaceVariant },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        modifier = modifier.clearAndSetSemantics { text = AnnotatedString("$title, ${note.trim()}") },
    ) { measurables, constraints ->
        val titleNatural = measurables[0].maxIntrinsicWidth(Constraints.Infinity)
        val noteNatural = measurables[1].maxIntrinsicWidth(Constraints.Infinity)
        val available = if (constraints.hasBoundedWidth) constraints.maxWidth else titleNatural + noteNatural
        val noteWidth = noteShare(available, titleNatural, noteNatural)
        val titleWidth = minOf(titleNatural, available - noteWidth)
        val titlePlaceable = measurables[0].measure(Constraints(maxWidth = titleWidth.coerceAtLeast(0)))
        val notePlaceable = measurables[1].measure(Constraints(maxWidth = noteWidth.coerceAtLeast(0)))
        val width = (titlePlaceable.width + notePlaceable.width).coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = maxOf(titlePlaceable.height, notePlaceable.height).coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(width, height) {
            titlePlaceable.placeRelative(0, 0)
            notePlaceable.placeRelative(titlePlaceable.width, 0)
        }
    }
}

private const val SEPARATOR = " · "

/**
 * The width that the note may take of a line of [available], when the title would take [title] and the note [note] if they were not
 * cut. All that fits is drawn whole; when it does not, the note gets what the title leaves but at least half of the line, never more than
 * it needs. The title gets the rest.
 */
internal fun noteShare(
    available: Int,
    title: Int,
    note: Int,
): Int {
    if (title + note <= available) return note
    return minOf(note, maxOf(available - title, available / 2))
}
