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
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The native decoder on a device: it loads, gives the content back exactly and reads dense codes in camera-like frames. */
@RunWith(AndroidJUnit4::class)
class UiseZxingCppQrDecoderDeviceTest {
    private val decoder = UiseZxingCppQrDecoder

    private fun matrixOf(data: ByteArray) = (uiseQrEncode(data) as UiseQrEncodeResult.Success).matrix

    private fun read(data: ByteArray) = decoder.decode(matrixOf(data).toBitmap(modulePx = 4).toUiseQrImage())

    @Test
    fun theNativeLibraryLoads() {
        assertTrue(decoder.isNative)
    }

    @Test
    fun contentComesBackExactly() {
        val binary = ByteArray(256) { it.toByte() }
        assertArrayEquals(binary, read(binary)!!.result.bytes)

        for (text in listOf("Hello, world", "0123456789", "HELLO 123 \$%*+-./:", "Привет, мир", "日本語 🙂")) {
            val found = read(text.encodeToByteArray())
            assertNotNull(text, found)
            assertEquals(text, found!!.result.text)
            assertArrayEquals(text, text.encodeToByteArray(), found.result.bytes)
        }

        val largest = Random(1).nextBytes(UiseQrLimits.MAX_BYTES)
        assertArrayEquals(largest, read(largest)!!.result.bytes)
    }

    @Test
    fun theCornersAreThoseOfTheCode() {
        // 4 pixels per module and a quiet zone of 4 modules: the code starts at 16.
        val matrix = matrixOf("corners".encodeToByteArray())
        val end = 16f + matrix.size * 4
        val corners = decoder.decode(matrix.toBitmap(modulePx = 4).toUiseQrImage())!!.corners
        val expected = listOf(16f to 16f, end to 16f, end to end, 16f to end)
        corners.zip(expected).forEach { (point, want) ->
            assertEquals("x of $corners", want.first, point.x, 4f)
            assertEquals("y of $corners", want.second, point.y, 4f)
        }
    }

    @Test
    fun aFrameWithPaddedRowsAndAShortLastRow() {
        val data = "padded rows".encodeToByteArray()
        val plain = matrixOf(data).toBitmap(modulePx = 4).toUiseQrImage()
        val stride = plain.width + 64
        val luminance = ByteArray(stride * (plain.height - 1) + plain.width) { 0x55 }
        for (y in 0 until plain.height) System.arraycopy(plain.luminance, y * plain.width, luminance, y * stride, plain.width)
        val found = decoder.decode(UiseQrImage(luminance, plain.width, plain.height, stride))
        assertArrayEquals(data, found!!.result.bytes)
    }

    @Test
    fun anInvertedCode() {
        val data = "inverted".encodeToByteArray()
        val image = matrixOf(data).toBitmap(modulePx = 4).toUiseQrImage()
        val inverted = image.luminance.map { (255 - (it.toInt() and 0xFF)).toByte() }.toByteArray()
        assertArrayEquals(data, decoder.decode(UiseQrImage(inverted, image.width, image.height))!!.result.bytes)
    }

    /**
     * The case that ZXing Java fails: the densest codes at under three pixels per module, turned, with grey blacks and
     * whites, in a 1080p frame. zxing-cpp has to read nearly all of them.
     */
    @Test
    fun denseCodesInCameraLikeFrames() {
        val random = Random(7)
        var native = 0
        var java = 0
        val count = 10
        repeat(count) { i ->
            val data = random.nextBytes(UiseQrLimits.MAX_BYTES - i * 50)
            val frame = cameraLikeFrame(matrixOf(data).toBitmap(modulePx = 1), pixelsPerModule = 2.8f, degrees = -5f + i)
            if (decoder.decode(frame)?.result?.bytes?.contentEquals(data) == true) native++
            if (UiseZxingQrDecoder.decode(frame)?.result?.bytes?.contentEquals(data) == true) java++
        }
        println("dense codes read: zxing-cpp $native of $count, ZXing Java $java of $count")
        assertTrue("zxing-cpp read $native of $count", native >= count - 1)
    }

    private fun cameraLikeFrame(code: Bitmap, pixelsPerModule: Float, degrees: Float): UiseQrImage {
        val frame = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(frame)
        canvas.drawARGB(255, 40, 40, 40)
        val place =
            Matrix().apply {
                postTranslate(-code.width / 2f, -code.height / 2f)
                postScale(pixelsPerModule, pixelsPerModule)
                postRotate(degrees)
                postTranslate(frame.width / 2f, frame.height / 2f)
            }
        // Black becomes 50 and white 210, as a screen looks through a camera.
        val contrast = ColorMatrix().apply { setScale(160f / 255, 160f / 255, 160f / 255, 1f) }
        contrast.postConcat(ColorMatrix(floatArrayOf(1f, 0f, 0f, 0f, 50f, 0f, 1f, 0f, 0f, 50f, 0f, 0f, 1f, 0f, 50f, 0f, 0f, 0f, 1f, 0f)))
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply { colorFilter = ColorMatrixColorFilter(contrast) }
        canvas.drawBitmap(code, place, paint)
        return frame.toUiseQrImage()
    }
}
