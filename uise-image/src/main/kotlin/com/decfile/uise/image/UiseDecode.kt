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

import android.content.Context
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The whole picture of [content], turned as its EXIF data says, with no side longer than [maxSide] pixels:
 * for previews and thumbnails. The picture is sampled while it is decoded, so a large one fits in memory.
 * An animated picture gives its first frame.
 *
 * Fails with an exception when the content cannot be read or is not a picture the platform decodes.
 *
 * @param content bytes, a file or a URI; a [UiseImageContent.Bitmap] is already decoded and is not accepted
 */
suspend fun uiseDecodeBounded(context: Context, content: UiseImageContent, maxSide: Int): Bitmap {
    require(maxSide > 0) { "maxSide must be positive" }
    require(content !is UiseImageContent.Bitmap) { "A bitmap is already decoded" }
    return withContext(Dispatchers.IO) { decodeBounded(context, content, maxSide) }
}
