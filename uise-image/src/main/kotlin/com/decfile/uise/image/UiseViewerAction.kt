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

package com.decfile.uise.image

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable

/**
 * Something the user can do with the picture on screen, such as share, save, forward or go to its message.
 *
 * [icon] is a one-colour drawable, such as `R.drawable.uise_ic_share_3`; [label] names the action for the
 * menu and for accessibility.
 *
 * The first actions get a button of their own in the bottom bar and the rest go into the menu of the top bar. [inBar] false keeps
 * an action out of the bottom bar whatever its place in the list, for one that must not sit where a stray tap is likely (next to
 * the system Back button) and has an effect that is hard to undo.
 */
@Immutable
class UiseViewerAction(
    @param:DrawableRes val icon: Int,
    val label: String,
    val inBar: Boolean = true,
    val onClick: (UiseViewerItem) -> Unit,
)

/** Which pictures the strip under the picture shows. */
enum class UiseViewerStripScope {
    /** The pictures next to the one on screen that have its [UiseViewerItem.groupId]: one message's album. */
    Album,

    /** Up to [UiseViewerStripRadius] pictures on each side of the one on screen. */
    Continuous,

    /** No strip. */
    None,
}

/** How many pictures on each side of the one on screen the [UiseViewerStripScope.Continuous] strip shows. */
const val UiseViewerStripRadius = 12

/** The indexes of the pictures the strip shows, or null when it shows none: fewer than two pictures. */
internal fun uiseStripRange(items: List<UiseViewerItem>, current: Int, scope: UiseViewerStripScope): IntRange? {
    if (current !in items.indices) return null
    val range =
        when (scope) {
            UiseViewerStripScope.None -> return null
            UiseViewerStripScope.Continuous ->
                (current - UiseViewerStripRadius).coerceAtLeast(0)..
                    (current + UiseViewerStripRadius).coerceAtMost(items.lastIndex)
            UiseViewerStripScope.Album -> {
                val group = items[current].groupId
                if (group.isNullOrBlank()) return null
                var first = current
                while (first > 0 && items[first - 1].groupId == group) first--
                var last = current
                while (last < items.lastIndex && items[last + 1].groupId == group) last++
                first..last
            }
        }
    return range.takeIf { it.last > it.first }
}
