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

package com.decfile.uise.markdown

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLayoutResult
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Long presses on the links of a `Text`. A finger held on a link calls [onLongClick] with its address, with the
 * vibration of a long press, and the link does not open when the finger is lifted. Taps on links, and presses
 * elsewhere, go on as before.
 *
 * Compose opens a link that is held and lifted, and a long press on it never reaches the parent: put this on the
 * `Text` to give links a menu. The address is the tag of a [LinkAnnotation.Clickable], as
 * [UiseInlineText.toAnnotatedString] makes them, or the address of a [LinkAnnotation.Url].
 *
 * @param layout the latest layout of the text, kept from its `onTextLayout`.
 */
fun Modifier.uiseLinkLongClick(layout: () -> TextLayoutResult?, onLongClick: (url: String) -> Unit): Modifier =
    this then LinkLongClickElement(layout, onLongClick)

private class LinkLongClickElement(
    private val layout: () -> TextLayoutResult?,
    private val onLongClick: (String) -> Unit,
) : ModifierNodeElement<LinkLongClickNode>() {
    override fun create() = LinkLongClickNode(layout, onLongClick)

    override fun update(node: LinkLongClickNode) {
        node.layout = layout
        node.onLongClick = onLongClick
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "uiseLinkLongClick"
    }

    override fun equals(other: Any?) =
        other is LinkLongClickElement && other.layout === layout && other.onLongClick === onLongClick

    override fun hashCode() = 31 * layout.hashCode() + onLongClick.hashCode()
}

/** Keeps its gesture across recompositions: new callbacks replace the old ones without restarting it. */
private class LinkLongClickNode(
    var layout: () -> TextLayoutResult?,
    var onLongClick: (String) -> Unit,
) : DelegatingNode(), CompositionLocalConsumerModifierNode {
    init {
        delegate(SuspendingPointerInputModifierNode { detectLinkLongPress() })
    }

    private suspend fun PointerInputScope.detectLinkLongPress() {
        awaitEachGesture {
            // The initial pass sees the press before the link under it does, so the link can be kept from opening.
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val url = layout()?.linkAt(down.position) ?: return@awaitEachGesture
            val released =
                withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val change =
                            awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id }
                        val moved = change != null && (change.position - down.position).getDistance() >
                            viewConfiguration.touchSlop
                        if (change == null || !change.pressed || change.isConsumed || moved) break
                    }
                }
            if (released != null) return@awaitEachGesture
            currentValueOf(LocalHapticFeedback).performHapticFeedback(HapticFeedbackType.LongPress)
            onLongClick(url)
            // Takes the rest of the gesture, so that the link sees its press cancelled when the finger is lifted.
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }
}

/**
 * The address of the link drawn under [position], if there is one. A finger a little outside the text counts as on
 * its edge: Compose gives a link a larger touch area than its text.
 */
internal fun TextLayoutResult.linkAt(finger: Offset): String? {
    val text = layoutInput.text
    val position = Offset(finger.x.coerceIn(0f, size.width - 1f), finger.y.coerceIn(0f, size.height - 1f))
    val nearest = getOffsetForPosition(position)
    // The nearest offset can be either side of the character under the finger, and is never far from the text.
    return listOf(nearest, nearest - 1)
        .filter { it in text.indices && getBoundingBox(it).contains(position) }
        .firstNotNullOfOrNull { offset ->
            text.getLinkAnnotations(offset, offset + 1).firstNotNullOfOrNull { range ->
                when (val link = range.item) {
                    // A tap on inline code is not a link: a long press on it is a long press on the message.
                    is LinkAnnotation.Clickable -> link.tag.takeUnless { it == CODE_CLICK_TAG }
                    is LinkAnnotation.Url -> link.url
                    else -> null
                }
            }
        }
}
