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
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntSize
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.sample.SampleImages
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class UiseCropOutputTest {
    @get:Rule val folder = TemporaryFolder()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val red = SampleImages.QuadrantColors[0]
    private val green = SampleImages.QuadrantColors[1]
    private val blue = SampleImages.QuadrantColors[2]
    private val yellow = SampleImages.QuadrantColors[3]

    private fun Bitmap.bytes(format: Bitmap.CompressFormat = Bitmap.CompressFormat.PNG): ByteArray =
        ByteArrayOutputStream().also { compress(format, 100, it) }.toByteArray()

    private fun source(bitmap: Bitmap, format: Bitmap.CompressFormat = Bitmap.CompressFormat.PNG) =
        UiseCropSource.of(context, UiseImageContent.Bytes(bitmap.bytes(format)))

    /** A JPEG file of [stored] pixels with an EXIF [orientation] and a camera maker's name. */
    private fun jpegWithExif(stored: Bitmap, orientation: Int): File {
        val file = folder.newFile()
        file.writeBytes(stored.bytes(Bitmap.CompressFormat.JPEG))
        ExifInterface(file).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
            setAttribute(ExifInterface.TAG_MAKE, "Sample camera")
            saveAttributes()
        }
        return file
    }

    /**
     * The pixels that a camera stores for [upright] with an EXIF [orientation], after the definition of the
     * orientations: which side of the shown picture the first row and the first column are.
     */
    private fun storedFor(upright: Bitmap, orientation: Int): Bitmap {
        val w = upright.width
        val h = upright.height
        val swapped = orientation >= 5
        val stored = Bitmap.createBitmap(if (swapped) h else w, if (swapped) w else h, Bitmap.Config.ARGB_8888)
        for (y in 0 until stored.height) {
            for (x in 0 until stored.width) {
                val (atX, atY) =
                    when (orientation) {
                        2 -> w - 1 - x to y
                        3 -> w - 1 - x to h - 1 - y
                        4 -> x to h - 1 - y
                        5 -> y to x
                        6 -> w - 1 - y to x
                        7 -> w - 1 - y to h - 1 - x
                        8 -> y to h - 1 - x
                        else -> x to y
                    }
                stored.setPixel(x, y, upright.getPixel(atX, atY))
            }
        }
        return stored
    }

    private fun assertColor(expected: Int, bitmap: Bitmap, x: Int, y: Int, tolerance: Int = 24) {
        val actual = bitmap.getPixel(x, y)
        val far =
            maxOf(
                abs(Color.red(actual) - Color.red(expected)),
                abs(Color.green(actual) - Color.green(expected)),
                abs(Color.blue(actual) - Color.blue(expected)),
            )
        assertTrue(
            "At $x,$y expected ${Integer.toHexString(expected)}, was ${Integer.toHexString(actual)}",
            far <= tolerance,
        )
    }

    /** The colours at the middles of the four quarters: top left, top right, bottom left, bottom right. */
    private fun assertQuadrants(bitmap: Bitmap, topLeft: Int, topRight: Int, bottomLeft: Int, bottomRight: Int) {
        val x = bitmap.width / 4
        val y = bitmap.height / 4
        assertColor(topLeft, bitmap, x, y)
        assertColor(topRight, bitmap, x * 3, y)
        assertColor(bottomLeft, bitmap, x, y * 3)
        assertColor(bottomRight, bitmap, x * 3, y * 3)
    }

    @Test
    fun theOutputHasTheAskedSize() {
        val source = source(SampleImages.quadrants(400, 300))
        for (size in listOf(IntSize(128, 128), IntSize(2048, 2048), IntSize(320, 180))) {
            val result = source.cut(UiseCropView(), size, allowUpscale = true)
            assertEquals(size, IntSize(result.width, result.height))
            assertEquals(Bitmap.Config.ARGB_8888, result.config)
        }
    }

    @Test
    fun withoutUpscalingItIsNoLargerThanWhatItIsCutFrom() {
        val source = source(SampleImages.quadrants(400, 300))
        val square = source.cut(UiseCropView(), IntSize(2048, 2048), allowUpscale = false)
        assertEquals(IntSize(300, 300), IntSize(square.width, square.height))
        val wide = source.cut(UiseCropView(zoom = 2f), IntSize(1600, 900), allowUpscale = false)
        assertEquals(IntSize(200, 113), IntSize(wide.width, wide.height))
        val small = source.cut(UiseCropView(), IntSize(100, 100), allowUpscale = false)
        assertEquals(IntSize(100, 100), IntSize(small.width, small.height))
    }

    @Test
    fun theOutputIsThePartUnderTheMask() {
        val source = source(SampleImages.quadrants(400, 400))
        assertQuadrants(source.cut(UiseCropView(), IntSize(200, 200), true), red, green, blue, yellow)

        // Twice as close, at the right bottom quarter: that colour alone, to the corners.
        val view = UiseCropView(zoom = 2f, center = Offset(0.75f, 0.75f))
        val part = source.cut(view, IntSize(100, 100), true)
        for ((x, y) in listOf(1 to 1, 98 to 1, 1 to 98, 98 to 98, 50 to 50)) assertColor(yellow, part, x, y)
    }

    @Test
    fun aWidePictureIsCutInItsMiddle() {
        val picture = SampleImages.quadrants(800, 400)
        val result = source(picture).cut(UiseCropView(), IntSize(100, 100), true)
        assertQuadrants(result, red, green, blue, yellow)
    }

    @Test
    fun aQuarterTurnIsCounterclockwise() {
        val source = source(SampleImages.quadrants(400, 400))
        val once = source.cut(UiseCropView(quarterTurns = 1), IntSize(100, 100), true)
        assertQuadrants(once, green, yellow, red, blue)
        val twice = source.cut(UiseCropView(quarterTurns = 2), IntSize(100, 100), true)
        assertQuadrants(twice, yellow, blue, green, red)
        val thrice = source.cut(UiseCropView(quarterTurns = 3), IntSize(100, 100), true)
        assertQuadrants(thrice, blue, red, yellow, green)
    }

    @Test
    fun everyExifOrientationIsApplied() {
        val upright = SampleImages.quadrants(160, 120)
        for (orientation in 1..8) {
            val file = jpegWithExif(storedFor(upright, orientation), orientation)
            val source = UiseCropSource.of(context, UiseImageContent.File(file))
            assertEquals("orientation $orientation", IntSize(160, 120), source.size)
            val result = source.cut(UiseCropView(), IntSize(160, 120), true)
            assertQuadrants(result, red, green, blue, yellow)
            val shown = source.display(2048)
            assertEquals("orientation $orientation", IntSize(160, 120), IntSize(shown.width, shown.height))
            assertQuadrants(shown, red, green, blue, yellow)
        }
    }

    @Test
    fun aTurnComesOnTopOfTheExifOrientation() {
        val upright = SampleImages.quadrants(160, 160)
        val file = jpegWithExif(storedFor(upright, 6), 6)
        val source = UiseCropSource.of(context, UiseImageContent.File(file))
        val result = source.cut(UiseCropView(quarterTurns = 1), IntSize(160, 160), true)
        assertQuadrants(result, green, yellow, red, blue)
    }

    @Test
    fun theOutputHasNoExifData() {
        val file = jpegWithExif(SampleImages.quadrants(160, 120), 6)
        val source = UiseCropSource.of(context, UiseImageContent.File(file))
        val result = UiseCropResult.Cropped(source.cut(UiseCropView(), IntSize(100, 100), true))
        for (format in listOf(Bitmap.CompressFormat.JPEG, Bitmap.CompressFormat.PNG)) {
            val bytes = result.encode(format)
            val exif = ExifInterface(ByteArrayInputStream(bytes))
            assertNull(exif.getAttribute(ExifInterface.TAG_MAKE))
            assertEquals(0, exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, 0))
            assertTrue("$format", !String(bytes, Charsets.ISO_8859_1).contains("Sample camera"))
        }
    }

    @Test
    fun transparencyIsKept() {
        val picture = SampleImages.quadrants(200, 200)
        for (y in 0 until 100) for (x in 0 until 200) picture.setPixel(x, y, Color.TRANSPARENT)
        val result = source(picture).cut(UiseCropView(), IntSize(100, 100), true)
        assertEquals(0, Color.alpha(result.getPixel(50, 25)))
        assertEquals(255, Color.alpha(result.getPixel(50, 75)))
        val written = UiseCropResult.Cropped(result).encode()
        val read = BitmapFactory.decodeByteArray(written, 0, written.size)
        assertEquals(0, Color.alpha(read.getPixel(50, 25)))
    }

    /** A picture whose every pixel differs from its neighbours a little, so that a seam or a shift would show. */
    private fun gradient(width: Int, height: Int): Bitmap {
        val pixels =
            IntArray(width * height) { Color.rgb(it % width * 255 / width, it / width * 255 / height, it % 7 * 30) }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun pixels(bitmap: Bitmap): IntArray =
        IntArray(bitmap.width * bitmap.height).also {
            bitmap.getPixels(it, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        }

    /** The largest difference of a colour channel between two pictures of the same size. */
    private fun largestDifference(first: Bitmap, second: Bitmap): Int {
        val a = pixels(first)
        val b = pixels(second)
        return a.indices.maxOf { index ->
            maxOf(
                abs(Color.red(a[index]) - Color.red(b[index])),
                abs(Color.green(a[index]) - Color.green(b[index])),
                abs(Color.blue(a[index]) - Color.blue(b[index])),
            )
        }
    }

    @Test
    fun cuttingInBandsLeavesNoSeams() {
        val png = source(gradient(300, 700))
        val exifJpeg = UiseCropSource.of(context, UiseImageContent.File(jpegWithExif(gradient(700, 300), 6)))
        for (source in listOf(png, exifJpeg)) {
            for (turns in 0..3) {
                // As large as the picture, and reduced so far that only every second pixel is decoded.
                for (output in listOf(IntSize(300, 300), IntSize(120, 120))) {
                    val view = UiseCropView(quarterTurns = turns)
                    val atOnce = source.cut(view, output, true, bandRows = 10_000)
                    val inBands = source.cut(view, output, true, bandRows = 32)
                    val difference = largestDifference(atOnce, inBands)
                    // Filtering is placed to a sixteenth of a pixel, so a reduced band may round otherwise. A seam
                    // or a band out of place differs by far more on this pattern.
                    val allowed = if (output.width == 300) 0 else 12
                    assertTrue("turns $turns, $output differs by $difference", difference <= allowed)
                    assertTrue(pixels(inBands).all { Color.alpha(it) == 255 })
                }
            }
        }
    }

    @Test
    fun cuttingByPartsGivesWhatTheWholePictureGives() {
        val picture = gradient(300, 200)
        val byParts = source(picture).cut(UiseCropView(zoom = 2f), IntSize(100, 100), true)
        val asBitmap = UiseCropSource.of(context, UiseImageContent.Bitmap(picture.asImageBitmap()))
        val whole = asBitmap.cut(UiseCropView(zoom = 2f), IntSize(100, 100), true)
        assertArrayEquals(pixels(whole), pixels(byParts))
    }

    @Test
    fun aLargeReductionAveragesTheDecodedPicture() {
        val checker =
            Bitmap.createBitmap(
                IntArray(512 * 512) { if ((it % 512 + it / 512) % 2 == 0) Color.BLACK else Color.WHITE },
                512,
                512,
                Bitmap.Config.ARGB_8888,
            )
        val source = UiseCropSource.of(context, UiseImageContent.Bitmap(checker.asImageBitmap()))
        val result = source.cut(UiseCropView(), IntSize(64, 64), true)
        assertColor(Color.rgb(128, 128, 128), result, 20, 20)
        assertColor(Color.rgb(128, 128, 128), result, 21, 20)
    }

    @Test
    fun aFileUriAndAGifAreOpened() {
        val file = folder.newFile()
        file.writeBytes(SampleImages.quadrants(100, 100).bytes())
        val fromUri = UiseCropSource.of(context, UiseImageContent.Uri(Uri.fromFile(file)))
        assertQuadrants(fromUri.cut(UiseCropView(), IntSize(100, 100), true), red, green, blue, yellow)

        val gif = UiseImageContent.Bytes(SampleImages.animatedGif(40, 30, listOf(red, green)))
        val fromGif = UiseCropSource.of(context, gif)
        assertEquals(IntSize(40, 30), fromGif.size)
        assertColor(red, fromGif.cut(UiseCropView(), IntSize(30, 30), true), 15, 15)
    }

    @Test
    fun theShownPictureIsBounded() {
        val source = source(gradient(900, 300))
        val shown = source.display(256)
        assertTrue("${shown.width}", shown.width in 129..256)
        assertEquals(3f, shown.width.toFloat() / shown.height, 0.05f)
    }

    @Test
    fun whatIsNoPictureCannotBeOpened() {
        assertThrows(IOException::class.java) {
            UiseCropSource.of(context, UiseImageContent.Bytes(ByteArray(100)))
        }
        assertThrows(IOException::class.java) {
            UiseCropSource.of(context, UiseImageContent.Bytes(byteArrayOf(-1, -40, -1, 0, 0)))
        }
    }

    @Test
    fun aSourceThatIsGoneWhenItIsCutGivesAFailure() = runBlocking {
        val file = folder.newFile()
        file.writeBytes(SampleImages.quadrants(100, 100).bytes())
        val source = UiseCropSource.of(context, UiseImageContent.File(file))
        assertTrue(cutUiseCrop(source, UiseCropView(), IntSize(50, 50), true) is UiseCropResult.Cropped)
        assertTrue(file.delete())
        val result = cutUiseCrop(source, UiseCropView(), IntSize(50, 50), true)
        assertEquals(UiseCropResult.Failed.Reason.Io, (result as UiseCropResult.Failed).reason)
    }
}
