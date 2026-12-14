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
 * A picture to show.
 *
 * Bytes, a file and a URI are decoded by the viewer: JPEG, PNG, WebP and HEIF are cut into tiles and only the
 * visible part is decoded at full size, so a picture of any size fits in memory. GIF and animated WebP are
 * played on Android 9 and later and show their first frame before that. Every other format, and a [Bitmap],
 * is shown as it is.
 */
@Immutable
sealed interface UiseImageContent {
    /** The bytes of an image file. The array must not change after it is given. */
    class Bytes(val data: ByteArray) : UiseImageContent

    data class File(val file: java.io.File) : UiseImageContent

    /** A `content:`, `file:` or `android.resource:` URI. */
    data class Uri(val uri: android.net.Uri) : UiseImageContent

    /** A picture that is already decoded. It is drawn at the size of the item. */
    data class Bitmap(val bitmap: ImageBitmap) : UiseImageContent
}
