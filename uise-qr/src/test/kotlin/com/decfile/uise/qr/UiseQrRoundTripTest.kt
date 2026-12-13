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
import android.graphics.Color
import android.graphics.Matrix
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A code that is drawn and then decoded gives back the same content. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xxhdpi")
class UiseQrRoundTripTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun matrixOf(data: ByteArray, ecc: UiseQrEcc = UiseQrEcc.Medium) =
        (uiseQrEncode(data, ecc) as UiseQrEncodeResult.Success).matrix

    private fun decode(bitmap: Bitmap) = UiseZxingQrDecoder.decode(bitmap.toUiseQrImage())

    private fun assertRoundTrip(data: ByteArray, ecc: UiseQrEcc = UiseQrEcc.Medium) {
        val found = decode(matrixOf(data, ecc).toBitmap(modulePx = 4))
        assertNotNull("not read: ${data.size} bytes, $ecc", found)
        assertArrayEquals("${data.size} bytes, $ecc", data, found!!.result.bytes)
    }

    private fun assertRoundTrip(text: String) {
        assertRoundTrip(text.encodeToByteArray())
        assertEquals(text, decode(matrixOf(text.encodeToByteArray()).toBitmap())!!.result.text)
    }

    @Test
    fun text() {
        assertRoundTrip("Hello, world")
        assertRoundTrip("https://example.com/invite/4f9a2c7e1b?x=1&y=%20")
        assertRoundTrip("0123456789012345678901234567890123456789")
        assertRoundTrip("HELLO WORLD 123 \$%*+-./:")
        assertRoundTrip("line one\nline two\ttab")
    }

    @Test
    fun textBeyondAscii() {
        assertRoundTrip("Привет, мир")
        assertRoundTrip("é à ü ß")
        assertRoundTrip("日本語のテキスト")
        assertRoundTrip("emoji 🙂🚀 mixed with digits 1234567890")
    }

    @Test
    fun binaryData() {
        assertRoundTrip(ByteArray(256) { it.toByte() })
        assertRoundTrip(byteArrayOf(0))
        assertRoundTrip(ByteArray(600) { 0xFF.toByte() })
    }

    /** The search for the finder patterns alone misses about one in ten of these. */
    @Test
    fun manyDenseCodes() {
        val random = java.util.Random(1)
        for (size in listOf(200, 600, 1200, 2331)) {
            repeat(10) { assertRoundTrip(ByteArray(size).also(random::nextBytes)) }
        }
    }

    @Test
    fun everyLevel() {
        for (ecc in UiseQrEcc.entries) assertRoundTrip(ByteArray(300) { (it * 7).toByte() }, ecc)
    }

    @Test
    fun theLargestCodes() {
        for (ecc in UiseQrEcc.entries) {
            assertRoundTrip(ByteArray(UiseQrLimits.maxBytes(ecc)) { (it * 31 + 7).toByte() }, ecc)
        }
    }

    @Test
    fun aRotatedCodeIsRead() {
        val upright = matrixOf("rotate me".encodeToByteArray()).toBitmap()
        for (degrees in listOf(90f, 180f, 270f, 30f)) {
            val rotated =
                Bitmap.createBitmap(
                    upright, 0, 0, upright.width, upright.height, Matrix().apply { postRotate(degrees) }, true,
                )
            val onWhite = createBitmap(rotated.width, rotated.height)
            Canvas(onWhite).apply {
                drawColor(Color.WHITE)
                drawBitmap(rotated, 0f, 0f, null)
            }
            assertEquals("$degrees", "rotate me", decode(onWhite)?.result?.text)
        }
    }

    @Test
    fun anInvertedCodeIsRead() {
        val image = matrixOf("inverted".encodeToByteArray()).toBitmap().toUiseQrImage()
        val inverted = ByteArray(image.luminance.size) { (255 - (image.luminance[it].toInt() and 0xFF)).toByte() }
        assertEquals("inverted", UiseZxingQrDecoder.decode(UiseQrImage(inverted, image.width, image.height))?.result?.text)
    }

    @Test
    fun rowsWithPaddingAreRead() {
        val image = matrixOf("padded".encodeToByteArray()).toBitmap().toUiseQrImage()
        val stride = image.width + 37
        // The last row ends at the width, as camera frames do.
        val padded = ByteArray(stride * (image.height - 1) + image.width)
        for (y in 0 until image.height) {
            image.luminance.copyInto(padded, y * stride, y * image.width, (y + 1) * image.width)
        }
        val found = UiseZxingQrDecoder.decode(UiseQrImage(padded, image.width, image.height, stride))
        assertEquals("padded", found?.result?.text)
    }

    @Test
    fun theCornersAreThoseOfTheCode() {
        val matrix = matrixOf("corners".encodeToByteArray())
        val corners = decode(matrix.toBitmap(modulePx = 10, quietZone = 4))!!.corners
        val near = 40f
        val far = 40f + matrix.size * 10
        val expected = listOf(near to near, far to near, far to far, near to far)
        expected.zip(corners).forEach { (point, corner) ->
            assertEquals(point.first, corner.x, 6f)
            assertEquals(point.second, corner.y, 6f)
        }
    }

    @Test
    fun theCornersOfAPureCodeAreFoundToo() {
        // 600 bytes of 0xFF are a code that only the pass for pure images reads.
        val matrix = matrixOf(ByteArray(600) { 0xFF.toByte() })
        val corners = decode(matrix.toBitmap(modulePx = 4, quietZone = 4))!!.corners
        assertEquals(16f, corners[0].x, 4f)
        assertEquals(16f, corners[0].y, 4f)
        assertEquals(16f + matrix.size * 4, corners[2].x, 4f)
        assertEquals(16f + matrix.size * 4, corners[2].y, 4f)
    }

    @Test
    fun noCodeGivesNothing() {
        val blank = createBitmap(200, 200).apply { eraseColor(Color.WHITE) }
        assertNull(decode(blank))
    }

    @Test
    fun aTransparentBackgroundCountsAsWhite() {
        val code = matrixOf("transparent".encodeToByteArray()).toBitmap()
        val pixels = IntArray(code.width * code.height)
        code.getPixels(pixels, 0, code.width, 0, 0, code.width, code.height)
        val cut = createBitmap(code.width, code.height)
        cut.setPixels(
            IntArray(pixels.size) { if (pixels[it] == Color.WHITE) Color.TRANSPARENT else pixels[it] },
            0, code.width, 0, 0, code.width, code.height,
        )
        assertEquals("transparent", decode(cut)?.result?.text)
    }

    @Test
    fun theComposableIsReadInLightTheme() = assertComposableRoundTrip(dark = false)

    @Test
    fun theComposableIsReadInDarkTheme() = assertComposableRoundTrip(dark = true)

    private fun assertComposableRoundTrip(dark: Boolean) {
        val data = ByteArray(400) { (it * 13).toByte() }
        composeRule.setContent {
            UiseTheme(darkTheme = dark) { UiseQrCode(data, Modifier.size(300.dp), contentDescription = "code") }
        }
        val drawn = composeRule.onNodeWithContentDescription("code").captureToImage().asAndroidBitmap()
        val bitmap = drawn.copy(Bitmap.Config.ARGB_8888, false)

        val found = decode(bitmap)
        assertNotNull(found)
        assertArrayEquals(data, found!!.result.bytes)

        // Black on white in both themes. An inverted code would also decode, so look at the pixels.
        val corner = found.corners[0]
        val module = (found.corners[1].x - corner.x) / matrixOf(data).size
        assertEquals(Color.WHITE, bitmap.getPixel((corner.x - 2 * module).toInt(), (corner.y - 2 * module).toInt()))
        assertEquals(Color.BLACK, bitmap.getPixel((corner.x + module / 2).toInt(), (corner.y + module / 2).toInt()))
    }
}
