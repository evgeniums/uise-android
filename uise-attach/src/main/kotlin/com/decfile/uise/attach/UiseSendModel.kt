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

package com.decfile.uise.attach

import androidx.compose.runtime.Immutable

/** The options of a send. The caller gives their first values and gets them back as the user left them. */
@Immutable
data class UiseSendOptions(
    val fullQuality: Boolean = false,
    val asDocuments: Boolean = false,
    val groupItems: Boolean = true,
    /** The user asks for these choices to be the first values next time; remembering them is the caller's. */
    val rememberChoice: Boolean = false,
)

/**
 * What may be sent, and how it is shown.
 *
 * @property maxItems the most items one send may hold; an addition that goes over it is refused whole. 0 or
 *   less: no limit
 * @property maxImageAspectRatio an image whose longer side is more than this times the shorter one is shown,
 *   and should be sent, as a file. 0 or less: no such rule
 * @property nonImageMimeTypes types that are files even though their name says image, in lower case
 * @property maxCommentLength the most characters of the comment. 0 or less: no limit
 */
@Immutable
data class UiseSendLimits(
    val maxItems: Int = 10,
    val maxImageAspectRatio: Int = 10,
    val nonImageMimeTypes: Set<String> = DefaultNonImageMimeTypes,
    val maxCommentLength: Int = 1000,
) {
    /**
     * Whether [item] is an image that can be worked on: it can be decoded and its type is not one of
     * [nonImageMimeTypes]. Its shape and the way it is sent do not matter.
     */
    internal fun isImage(item: UiseAttachItem): Boolean =
        item.mimeType.startsWith("image/") &&
            item.mimeType !in nonImageMimeTypes &&
            item.width > 0 &&
            item.height > 0

    /**
     * Whether [item] is a photo: an image of a shape that is shown as a picture. Whether it is sent as one also
     * depends on [UiseSendOptions.asDocuments].
     */
    fun isPhoto(item: UiseAttachItem): Boolean {
        if (!isImage(item)) return false
        if (maxImageAspectRatio <= 0) return true
        val longer = maxOf(item.width, item.height).toLong()
        val shorter = minOf(item.width, item.height).toLong()
        return longer <= shorter * maxImageAspectRatio
    }

    companion object {
        /** Image formats that many receivers cannot show. */
        val DefaultNonImageMimeTypes: Set<String> =
            setOf(
                "image/heic",
                "image/heif",
                "image/heic-sequence",
                "image/heif-sequence",
                "image/tiff",
                "image/x-tiff",
            )
    }
}

/** How the screen shown before sending ended. */
@Immutable
sealed interface UiseSendFilesResult {
    data class Send(val items: List<UiseAttachItem>, val options: UiseSendOptions, val comment: String) :
        UiseSendFilesResult

    /** The user left without sending. [comment] is what was in the comment field, for the caller to keep. */
    data class Cancel(val comment: String) : UiseSendFilesResult
}

/** What became of an addition of items. */
@Immutable
sealed interface UiseAddResult {
    /** [count] items were added; those already listed are not counted. */
    data class Added(val count: Int) : UiseAddResult

    /** The [rejected] items would have gone over the limit, so none of them was added. */
    data class TooMany(val rejected: Int) : UiseAddResult
}
