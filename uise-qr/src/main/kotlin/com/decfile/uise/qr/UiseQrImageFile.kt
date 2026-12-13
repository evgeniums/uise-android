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

package com.decfile.uise.qr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.graphics.scale
import java.io.IOException
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Images are read at this size first: enough for a code that fills a good part of the picture. */
private const val FIRST_MAX_SIDE = 2048

/** The second try for larger images, in which the code may be small. */
private const val LAST_MAX_SIDE = 4096

/** A single picture gets one chance, unlike a camera: these sizes often read what the original does not. */
private val SCALES = listOf(1f, 0.9f, 0.8f, 1.3f, 0.65f)

/**
 * The code in an image, for example one picked in the gallery or opened from a file. Null when there is no
 * readable code, or the image cannot be read.
 */
suspend fun uiseDecodeQrFromImage(
    context: Context,
    uri: Uri,
    decoder: UiseQrDecoder = UiseZxingCppQrDecoder,
): UiseQrResult? =
    withContext(Dispatchers.IO) {
        try {
            val first = loadBitmap(context, uri, FIRST_MAX_SIDE) ?: return@withContext null
            decodeStill(first.bitmap, decoder)
                ?: if (first.reduced) {
                    loadBitmap(context, uri, LAST_MAX_SIDE)?.let { decodeStill(it.bitmap, decoder) }
                } else {
                    null
                }
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

internal fun decodeStill(bitmap: Bitmap, decoder: UiseQrDecoder): UiseQrResult? =
    SCALES.firstNotNullOfOrNull { factor ->
        val sized =
            if (factor == 1f) {
                bitmap
            } else {
                bitmap.scale(
                    (bitmap.width * factor).toInt().coerceAtLeast(1),
                    (bitmap.height * factor).toInt().coerceAtLeast(1),
                )
            }
        decoder.decode(sized.toUiseQrImage())?.result
    }

private class Loaded(val bitmap: Bitmap, val reduced: Boolean)

/** The image with no side longer than [maxSide]. */
private fun loadBitmap(context: Context, uri: Uri, maxSide: Int): Loaded? {
    fun read(options: BitmapFactory.Options): Bitmap? {
        val stream = context.contentResolver.openInputStream(uri) ?: return null
        return stream.use { BitmapFactory.decodeStream(it, null, options) }
    }

    // Reads the size only; nothing is returned.
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    read(bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sample = 1
    while (max(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2
    val bitmap = read(BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
    return Loaded(bitmap, reduced = sample > 1)
}
