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

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.Flow

/** What a [UiseImageLoader] reports. */
@Immutable
sealed interface UiseImageLoad {
    /** Still loading. [fraction] is 0..1, or null when it is not known. */
    data class Progress(val fraction: Float? = null) : UiseImageLoad

    /**
     * A picture to show. A loader may report a small one first and a better one later; the last one has
     * [isFinal] set. The zoom of the user is kept when a better picture replaces a smaller one.
     */
    data class Ready(val content: UiseImageContent, val isFinal: Boolean = true) : UiseImageLoad

    /** The picture could not be loaded. [message] is shown to the user, if given. */
    data class Failed(val message: String? = null) : UiseImageLoad
}

/**
 * Where the pictures come from.
 *
 * [load] is collected while the item is near the one on screen, and cancelled when it is not. The flow ends
 * with a final [UiseImageLoad.Ready] or with [UiseImageLoad.Failed]; an exception counts as a failure.
 * [userRetry] is true only when the user pressed "Retry" for this item, never for an automatic call.
 */
fun interface UiseImageLoader {
    fun load(item: UiseViewerItem, userRetry: Boolean): Flow<UiseImageLoad>
}
