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

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream

/** How the cropper ended. */
sealed interface UiseCropResult {
    /**
     * The picture under the mask, at the size asked for. It is an `ARGB_8888` bitmap, upright, with transparency
     * where the source had it. A circular mask gives a square picture: the circle is only a preview. The caller
     * owns the bitmap.
     */
    class Cropped(val bitmap: Bitmap) : UiseCropResult {
        /** The picture as an image file. The file has no EXIF data. JPEG has no transparency. */
        fun encode(format: Bitmap.CompressFormat = Bitmap.CompressFormat.PNG, quality: Int = 100): ByteArray {
            val out = ByteArrayOutputStream()
            check(bitmap.compress(format, quality, out)) { "The picture cannot be written as $format" }
            return out.toByteArray()
        }
    }

    /** The user left without a picture. */
    data object Cancelled : UiseCropResult

    /** No picture could be made. */
    class Failed(val reason: Reason, val cause: Throwable?) : UiseCropResult {
        enum class Reason {
            /** The source could not be opened or is not a picture. */
            Unreadable,

            /** There was not enough memory to cut the picture. */
            OutOfMemory,

            /** The source could not be read while the picture was cut. */
            Io,
        }
    }
}
