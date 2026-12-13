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

/**
 * The content of a read code.
 *
 * @param text the content as text: UTF-8 when [bytes] are valid UTF-8, else one character per byte or what the
 *   code declares.
 * @param bytes the content as it is in the code. Use it for binary data.
 */
class UiseQrResult(val text: String, val bytes: ByteArray) {
    override fun equals(other: Any?): Boolean =
        other is UiseQrResult && text == other.text && bytes.contentEquals(other.bytes)

    override fun hashCode(): Int = 31 * text.hashCode() + bytes.contentHashCode()

    /** Without the content: it may be a secret. */
    override fun toString(): String = "UiseQrResult(${bytes.size} bytes)"
}

/** A position in the pixels of an image. */
data class UiseQrPoint(val x: Float, val y: Float)

/**
 * A code found in an image.
 *
 * @param corners the corners of the code (without the quiet zone) in image pixels, in the order top left,
 *   top right, bottom right, bottom left of the code itself.
 */
class UiseQrDetection(val result: UiseQrResult, val corners: List<UiseQrPoint>)

/**
 * A grey image: one byte of brightness per pixel, row by row, [rowStride] bytes from one row to the next.
 * The last row may end after [width] bytes.
 */
class UiseQrImage(val luminance: ByteArray, val width: Int, val height: Int, val rowStride: Int = width) {
    init {
        require(width > 0 && height > 0 && rowStride >= width) { "Bad image: $width x $height, stride $rowStride" }
        require(luminance.size >= rowStride * (height - 1) + width) { "Image data is too short: ${luminance.size}" }
    }
}

/** Finds and reads one QR code. Implement it to use another decoder than [UiseZxingCppQrDecoder]. */
fun interface UiseQrDecoder {
    /** The code in [image], or null. Called off the main thread. */
    fun decode(image: UiseQrImage): UiseQrDetection?
}

/** The brightness of a bitmap; transparent pixels count as white. The bitmap must not be a hardware one. */
fun Bitmap.toUiseQrImage(): UiseQrImage {
    val pixels = IntArray(width * height)
    getPixels(pixels, 0, width, 0, 0, width, height)
    val luminance =
        ByteArray(pixels.size) { i ->
            val p = pixels[i]
            val alpha = p ushr 24
            val grey = (306 * (p shr 16 and 0xFF) + 601 * (p shr 8 and 0xFF) + 117 * (p and 0xFF)) shr 10
            ((grey * alpha + 255 * (255 - alpha)) / 255).toByte()
        }
    return UiseQrImage(luminance, width, height)
}
