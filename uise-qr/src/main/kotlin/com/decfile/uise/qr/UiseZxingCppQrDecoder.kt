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

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.core.graphics.createBitmap
import java.nio.ByteBuffer
import zxingcpp.BarcodeReader

/**
 * The decoder of [zxing-cpp](https://github.com/zxing-cpp/zxing-cpp), the C++ port of ZXing: native code, no Google
 * Play services. It reads dense codes in camera frames far more often than [UiseZxingQrDecoder] (see docs/qrcode.md).
 *
 * Where its native library cannot be loaded (on the JVM in unit tests, or in an app built without the library for the
 * device's ABI), it reads with [UiseZxingQrDecoder] instead.
 */
object UiseZxingCppQrDecoder : UiseQrDecoder {
    private val reader: BarcodeReader? by lazy {
        try {
            BarcodeReader(
                BarcodeReader.Options(
                    formats = setOf(BarcodeReader.Format.QR_CODE),
                    tryHarder = true,
                    tryInvert = true,
                    tryDownscale = true,
                ),
            )
        } catch (_: LinkageError) {
            null
        }
    }

    /** Whether the native decoder reads; false when [UiseZxingQrDecoder] stands in for it. */
    val isNative: Boolean get() = reader != null

    // Kept from frame to frame: a frame of a 4K camera is 8 MB. Guarded by this object.
    private var bitmap: Bitmap? = null
    private var rows = ByteArray(0)

    override fun decode(image: UiseQrImage): UiseQrDetection? {
        val reader = reader ?: return UiseZxingQrDecoder.decode(image)
        val found =
            synchronized(this) {
                try {
                    reader.read(bitmapOf(image), Rect(0, 0, image.width, image.height))
                } catch (_: RuntimeException) {
                    // A fault of the library on an odd frame must not take the app down.
                    emptyList()
                }
            }.firstOrNull { it.bytes != null } ?: return null

        val bytes = found.bytes ?: return null
        val text =
            utf8OrNull(bytes)
                ?: found.text?.takeIf { found.contentType == BarcodeReader.ContentType.TEXT }
                ?: String(bytes, Charsets.ISO_8859_1)
        val corners =
            with(found.position) {
                listOf(topLeft, topRight, bottomRight, bottomLeft).map { UiseQrPoint(it.x.toFloat(), it.y.toFloat()) }
            }
        return UiseQrDetection(UiseQrResult(text, bytes), corners)
    }

    /** The image as a grey bitmap, [UiseQrImage.rowStride] wide: the decoder is told to read [UiseQrImage.width] of it. */
    private fun bitmapOf(image: UiseQrImage): Bitmap {
        val current = bitmap
        val target =
            if (current != null && current.width == image.rowStride && current.height == image.height) {
                current
            } else {
                current?.recycle()
                createBitmap(image.rowStride, image.height, Bitmap.Config.ALPHA_8).also { bitmap = it }
            }
        val size = target.rowBytes * image.height
        val pixels =
            if (target.rowBytes == image.rowStride && image.luminance.size >= size) {
                image.luminance
            } else {
                // The last row of a camera frame may be short, and the bitmap may pad its rows.
                if (rows.size != size) rows = ByteArray(size)
                for (y in 0 until image.height) {
                    System.arraycopy(image.luminance, y * image.rowStride, rows, y * target.rowBytes, image.width)
                }
                rows
            }
        target.copyPixelsFromBuffer(ByteBuffer.wrap(pixels, 0, size))
        return target
    }
}
