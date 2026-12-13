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
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class UiseQrImageFileTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun codeOf(data: ByteArray, modulePx: Int = 5) =
        (uiseQrEncode(data) as UiseQrEncodeResult.Success).matrix.toBitmap(modulePx)

    private fun fileOf(bitmap: Bitmap): Uri {
        val file = File.createTempFile("code", ".png", context.cacheDir)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return Uri.fromFile(file)
    }

    private fun read(uri: Uri) = runBlocking { uiseDecodeQrFromImage(context, uri) }

    @Test
    fun aCodeIsReadFromAFile() {
        assertEquals("from a file", read(fileOf(codeOf("from a file".encodeToByteArray())))?.text)
    }

    @Test
    fun anImageWithoutACodeGivesNothing() {
        assertNull(read(fileOf(createBitmap(300, 300).apply { eraseColor(Color.WHITE) })))
    }

    @Test
    fun aFileThatIsNotThereOrNotAnImageGivesNothing() {
        assertNull(read(Uri.fromFile(File(context.cacheDir, "missing.png"))))
        val text = File.createTempFile("text", ".png", context.cacheDir).apply { writeText("not an image") }
        assertNull(read(Uri.fromFile(text)))
    }

    @Test
    fun aLargeImageIsReduced() {
        val code = codeOf("large".encodeToByteArray(), modulePx = 100)
        assertTrue(code.width > 2048)
        assertEquals("large", read(fileOf(code))?.text)
    }

    /** A code small in a large photo is lost when the image is reduced, and found at full size. */
    @Test
    fun aSmallCodeInALargeImageIsReadAtFullSize() {
        val photo = createBitmap(3000, 3000).apply { eraseColor(Color.WHITE) }
        val code = codeOf(ByteArray(900) { (it * 7).toByte() }, modulePx = 2)
        Canvas(photo).drawBitmap(code, 1200f, 900f, null)
        var reducedReads = 0
        val decoder =
            UiseQrDecoder { image ->
                val detection = if (image.width > 2048) UiseZxingQrDecoder.decode(image) else null
                if (detection == null) reducedReads++
                detection
            }
        val result = runBlocking { uiseDecodeQrFromImage(context, fileOf(photo), decoder) }
        assertEquals(900, result?.bytes?.size)
        assertTrue(reducedReads > 0)
    }

    /** Turned and tilted codes, of which the first pass alone misses some: other sizes of the image help. */
    @Test
    fun otherSizesReadWhatTheImageAsItIsDoesNot() {
        val random = java.util.Random(1)
        var asItIs = 0
        var withSizes = 0
        repeat(40) {
            val bitmap = tilted(codeOf(ByteArray(1700).also(random::nextBytes)))
            if (UiseZxingQrDecoder.decode(bitmap.toUiseQrImage()) != null) asItIs++
            if (decodeStill(bitmap, UiseZxingQrDecoder) != null) withSizes++
        }
        assertTrue("as it is $asItIs, with sizes $withSizes", withSizes >= asItIs + 8)
    }

    private fun tilted(code: Bitmap): Bitmap {
        val w = code.width.toFloat()
        val matrix =
            Matrix().apply {
                val square = floatArrayOf(0f, 0f, w, 0f, w, w, 0f, w)
                val narrowTop = floatArrayOf(w * 0.04f, 0f, w * 0.96f, 0f, w, w, 0f, w)
                setPolyToPoly(square, 0, narrowTop, 0, 4)
                postRotate(3f, w / 2, w / 2)
                postTranslate(w * 0.25f, w * 0.25f)
            }
        val out = createBitmap((w * 1.5f).toInt(), (w * 1.5f).toInt())
        Canvas(out).apply {
            drawColor(Color.WHITE)
            drawBitmap(code, matrix, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        return out
    }
}
