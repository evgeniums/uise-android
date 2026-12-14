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
import androidx.compose.ui.graphics.ImageBitmap

/**
 * One image of a viewer.
 *
 * [key] identifies the entry by its place in the sequence the caller walks, not by the picture: the same
 * picture twice is two keys. It must be a type that a `Bundle` can hold, because it is saved with the state.
 *
 * [width] and [height] are the size of the picture as it is shown, after any EXIF rotation. The [placeholder]
 * is drawn at this size, so that the picture does not jump when the full one arrives. It may be of another
 * shape, such as a square thumbnail: it then fills the rectangle and is cut at the edges, never stretched.
 */
@Immutable
data class UiseViewerItem(
    val key: Any,
    val width: Int,
    val height: Int,
    val placeholder: ImageBitmap? = null,
    val title: String? = null,
    val subtitle: String? = null,
    val caption: String? = null,
    val groupId: String? = null,
)
