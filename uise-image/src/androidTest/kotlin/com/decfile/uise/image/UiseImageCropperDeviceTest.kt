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
import android.graphics.Color
import android.os.Debug
import android.os.SystemClock
import android.util.Log
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.unit.IntSize
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.decfile.uise.sample.SampleImages
import com.decfile.uise.theme.UiseTheme
import java.io.File
import kotlin.concurrent.thread
import kotlin.math.abs
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val Tag = "UiseCropperDeviceTest"

private const val Megabyte = 1024 * 1024

/**
 * How much more memory the screen may take at its largest while a large picture is shown and cut. The picture of
 * 48 million pixels alone would be 192 MB if it were decoded whole.
 */
private const val MemoryBound = 100L * Megabyte

/** The output alone: a growth smaller than that means that the measurement is wrong. */
private const val OutputMemory = 2048L * 2048 * 4

@RunWith(AndroidJUnit4::class)
class UiseImageCropperDeviceTest {
    @get:Rule
    val compose = createComposeRule()

    private val directory = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
    private val files = mutableListOf<File>()

    private lateinit var state: UiseCropState
    private var result: UiseCropResult? = null

    @After
    fun delete() {
        files.forEach { it.delete() }
    }

    private fun file(name: String) = File(directory, name).also { files += it }

    private fun show(file: File) {
        val content = UiseImageContent.File(file)
        compose.setContent {
            UiseTheme(darkTheme = true) {
                state = rememberUiseCropState()
                UiseImageCropper(content, IntSize(2048, 2048), onResult = { result = it }, state = state)
            }
        }
        compose.waitUntil(60_000) { state.bounds != null }
    }

    private fun done(): Bitmap {
        compose.onNodeWithText("Done").performClick()
        compose.waitUntil(60_000) { result != null }
        return (result as UiseCropResult.Cropped).bitmap
    }

    private fun assertColor(expected: Int, bitmap: Bitmap, x: Float, y: Float) {
        val actual = bitmap.getPixel((x * bitmap.width).toInt(), (y * bitmap.height).toInt())
        val difference =
            maxOf(
                abs(Color.red(actual) - Color.red(expected)),
                abs(Color.green(actual) - Color.green(expected)),
                abs(Color.blue(actual) - Color.blue(expected)),
            )
        assertTrue("At $x, $y: ${"%06X".format(actual and 0xFFFFFF)}", difference <= 12)
    }

    /** Runs [block] and gives how much the memory in use grew at its largest, looked at every few milliseconds. */
    private fun memoryGrowth(block: () -> Unit): Long {
        val runtime = Runtime.getRuntime()
        // Bitmaps are kept in the native heap from Android 8 on, and in the other one before.
        fun used() = runtime.totalMemory() - runtime.freeMemory() + Debug.getNativeHeapAllocatedSize()
        // What the test itself made a picture of is freed some time after it is dropped. Measured too early, its
        // going would hide what the screen takes.
        repeat(10) {
            runtime.gc()
            runtime.runFinalization()
            Thread.sleep(200)
        }
        val before = used()
        var peak = before
        var running = true
        val watch = thread {
            while (running) {
                peak = maxOf(peak, used())
                Thread.sleep(2)
            }
        }
        try {
            block()
        } finally {
            running = false
            watch.join()
        }
        return peak - before
    }

    @Test
    fun aPhotoOf48MillionPixelsIsZoomedAndCutWithinItsBounds() {
        val photo = file("cropper-48mp.jpg")
        // Stored on its side, as a camera does: upright it is 6000 by 8000, and its quarters are blue, red, yellow
        // and green.
        val pixels = SampleImages.quadrants(8000, 6000)
        photo.outputStream().use { pixels.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        pixels.recycle()
        ExifInterface(photo).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }

        lateinit var cut: Bitmap
        var time = 0L
        val growth = memoryGrowth {
            val started = SystemClock.elapsedRealtime()
            show(photo)
            repeat(3) {
                compose.onNodeWithTag(UiseCropPictureTag).performTouchInput {
                    val step = Offset(width * 0.05f, 0f)
                    pinch(center - step, center - step * 8f, center + step, center + step * 8f)
                }
            }
            compose.waitForIdle()
            assertEquals(UiseCropMaxZoom, state.zoom, 0f)
            compose.waitUntil(30_000) { state.detail != null }
            compose.runOnUiThread { state.reset() }
            compose.waitForIdle()
            cut = done()
            time = SystemClock.elapsedRealtime() - started
        }
        Log.i(Tag, "48 MP: ${growth / Megabyte} MB at most, $time ms")

        assertEquals(2048 to 2048, cut.width to cut.height)
        val (red, green, blue, yellow) = SampleImages.QuadrantColors
        assertColor(blue, cut, 0.25f, 0.25f)
        assertColor(red, cut, 0.75f, 0.25f)
        assertColor(yellow, cut, 0.25f, 0.75f)
        assertColor(green, cut, 0.75f, 0.75f)
        assertTrue("${growth / Megabyte} MB", growth in OutputMemory..MemoryBound)
    }

    @Test
    fun aPictureOf192MillionPixelsOpensAndIsCut() {
        val picture = file("cropper-192mp.png")
        picture.outputStream().use { SampleImages.writeCheckerPng(it, 16000, 12000, 4000, 0xD02020, 0x2050D0) }

        lateinit var cut: Bitmap
        var shown = 0L
        var cutting = 0L
        val growth = memoryGrowth {
            val started = SystemClock.elapsedRealtime()
            show(picture)
            shown = SystemClock.elapsedRealtime() - started
            cut = done()
            cutting = SystemClock.elapsedRealtime() - started - shown
        }
        Log.i(
            Tag,
            "192 MP: ${growth / Megabyte} MB at most, shown in $shown ms, " +
                "cut in $cutting ms",
        )

        assertEquals(2048 to 2048, cut.width to cut.height)
        // The mask takes the middle 12000 of the 16000 pixels across.
        assertColor(0xD02020, cut, 0.1f, 0.1f)
        assertColor(0x2050D0, cut, 0.3f, 0.1f)
        assertColor(0x2050D0, cut, 0.1f, 0.5f)
        assertTrue("${growth / Megabyte} MB", growth in OutputMemory..MemoryBound)
    }
}
