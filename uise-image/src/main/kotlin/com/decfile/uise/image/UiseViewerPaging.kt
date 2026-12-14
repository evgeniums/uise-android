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

/** The end of the list of a viewer that more pictures are asked for. */
enum class UiseViewerDirection {
    /** Earlier pictures, before the first one in the list. */
    Before,

    /** Later pictures, after the last one in the list. */
    After,
}

/**
 * When a viewer asks for more pictures: when the picture on screen is fewer than [threshold] pictures from an
 * end that has more, and no request for that end is still open.
 *
 * A request counts as answered when the picture at that end changes. [expire] forgets the open requests, so
 * that one that was cancelled or lost can be made again.
 */
internal class UiseViewerPaging(private val threshold: Int = DefaultThreshold) {
    private var openBefore: Any? = None
    private var openAfter: Any? = None

    /** The ends to ask for now; each is then open until it is answered or expires. */
    fun due(
        index: Int,
        size: Int,
        firstKey: Any?,
        lastKey: Any?,
        hasMoreBefore: Boolean,
        hasMoreAfter: Boolean,
    ): List<UiseViewerDirection> {
        if (openBefore !== None && openBefore != firstKey) openBefore = None
        if (openAfter !== None && openAfter != lastKey) openAfter = None

        val due = mutableListOf<UiseViewerDirection>()
        if (hasMoreBefore && openBefore === None && (size == 0 || index < threshold)) {
            openBefore = firstKey
            due += UiseViewerDirection.Before
        }
        if (hasMoreAfter && openAfter === None && (size == 0 || size - 1 - index < threshold)) {
            openAfter = lastKey
            due += UiseViewerDirection.After
        }
        return due
    }

    fun expire() {
        openBefore = None
        openAfter = None
    }

    private object None

    companion object {
        /** As on the desktop: more are asked for when the picture is fewer than this many from an end. */
        const val DefaultThreshold = 6

        /** After this long without an answer a request may be made again. */
        const val RearmMillis = 10_000L
    }
}
