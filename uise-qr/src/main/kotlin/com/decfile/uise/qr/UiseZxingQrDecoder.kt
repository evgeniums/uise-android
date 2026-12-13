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

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.Result
import com.google.zxing.ResultMetadataType
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.detector.FinderPattern
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import kotlin.math.hypot

/**
 * The decoder of the ZXing library: pure Java, no Google Play services. Reads dark and inverted codes, but misses many
 * dense ones in camera frames: [UiseZxingCppQrDecoder] is the default, and falls back to this one.
 */
object UiseZxingQrDecoder : UiseQrDecoder {
    private val hints =
        mapOf(
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.ALSO_INVERTED to true,
            // One character per byte, so that the bytes can be had back from the text.
            DecodeHintType.CHARACTER_SET to Charsets.ISO_8859_1.name(),
        )

    // For an image that holds nothing but an upright code with a white margin. The search for the finder
    // patterns misses some of those, more often the denser they are.
    private val pureHints = hints + (DecodeHintType.PURE_BARCODE to true)

    override fun decode(image: UiseQrImage): UiseQrDetection? {
        val source =
            PlanarYUVLuminanceSource(
                image.luminance, image.rowStride, image.height, 0, 0, image.width, image.height, false,
            )
        // A new bitmap for each pass: trying inverted colours changes its pixels.
        val searched = BinaryBitmap(HybridBinarizer(source))
        read(searched, hints)?.let { return UiseQrDetection(resultOf(it), cornersOf(it)) }

        val pure = BinaryBitmap(HybridBinarizer(source))
        read(pure, pureHints)?.let { return UiseQrDetection(resultOf(it), enclosingCornersOf(pure)) }
        return null
    }

    private fun read(bitmap: BinaryBitmap, hints: Map<DecodeHintType, Any>): Result? =
        try {
            MultiFormatReader().decode(bitmap, hints)
        } catch (_: NotFoundException) {
            null
        } catch (_: RuntimeException) {
            // A fault of the library on an odd frame must not take the app down.
            null
        }

    /** A pure code is all the dark there is in the image. */
    private fun enclosingCornersOf(bitmap: BinaryBitmap): List<UiseQrPoint> {
        val (left, top, width, height) = bitmap.blackMatrix.enclosingRectangle ?: return emptyList()
        val right = (left + width).toFloat()
        val bottom = (top + height).toFloat()
        return listOf(
            UiseQrPoint(left.toFloat(), top.toFloat()),
            UiseQrPoint(right, top.toFloat()),
            UiseQrPoint(right, bottom),
            UiseQrPoint(left.toFloat(), bottom),
        )
    }

    private fun resultOf(found: Result): UiseQrResult {
        val text = found.text
        val segments =
            (found.resultMetadata?.get(ResultMetadataType.BYTE_SEGMENTS) as? List<*>)
                ?.filterIsInstance<ByteArray>()
                ?.fold(ByteArray(0)) { all, part -> all + part }
        val bytes =
            when {
                // The code declares UTF-8 (or is ASCII): the segments are the content.
                segments != null && segments.decodeToString() == text -> segments
                // One character per byte, numeric and alphanumeric parts included.
                text.all { it.code <= 0xFF } -> text.toByteArray(Charsets.ISO_8859_1)
                else -> text.encodeToByteArray()
            }
        return UiseQrResult(utf8OrNull(bytes) ?: text, bytes)
    }

    /** ZXing reports the centres of the finder patterns; they are 3.5 modules inside the corners. */
    private fun cornersOf(found: Result): List<UiseQrPoint> {
        val points = found.resultPoints ?: return emptyList()
        if (points.size < 3) return emptyList()
        val (bottomLeft, topLeft, topRight) = points
        val module = (topLeft as? FinderPattern)?.estimatedModuleSize ?: 0f

        val rightLength = hypot(topRight.x - topLeft.x, topRight.y - topLeft.y).coerceAtLeast(1f)
        val downLength = hypot(bottomLeft.x - topLeft.x, bottomLeft.y - topLeft.y).coerceAtLeast(1f)
        val out = 3.5f * module
        val rx = (topRight.x - topLeft.x) / rightLength * out
        val ry = (topRight.y - topLeft.y) / rightLength * out
        val dx = (bottomLeft.x - topLeft.x) / downLength * out
        val dy = (bottomLeft.y - topLeft.y) / downLength * out

        return listOf(
            UiseQrPoint(topLeft.x - rx - dx, topLeft.y - ry - dy),
            UiseQrPoint(topRight.x + rx - dx, topRight.y + ry - dy),
            UiseQrPoint(topRight.x + bottomLeft.x - topLeft.x + rx + dx, topRight.y + bottomLeft.y - topLeft.y + ry + dy),
            UiseQrPoint(bottomLeft.x - rx + dx, bottomLeft.y - ry + dy),
        )
    }
}

/** [bytes] as text when they are valid UTF-8. */
internal fun utf8OrNull(bytes: ByteArray): String? =
    try {
        Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
    } catch (_: CharacterCodingException) {
        null
    }
