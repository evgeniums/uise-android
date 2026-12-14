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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.unit.IntRect
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import me.saket.telephoto.zoomable.ZoomableState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.flow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xhdpi")
class UiseZoomablePageTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var zoom: ZoomableState
    private var rotation by mutableIntStateOf(0)

    private fun bitmap(color: Int, width: Int = 64, height: Int = 64) =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }.asImageBitmap()

    /** A loader that reports what the test sends, and records how it was called. */
    private class FakeLoader : UiseImageLoader {
        val calls = mutableListOf<Boolean>()
        val channels = mutableListOf<Channel<UiseImageLoad>>()

        override fun load(item: UiseViewerItem, userRetry: Boolean): kotlinx.coroutines.flow.Flow<UiseImageLoad> {
            calls += userRetry
            val channel = Channel<UiseImageLoad>(Channel.UNLIMITED)
            channels += channel
            return channel.consumeAsFlow()
        }

        fun send(load: UiseImageLoad) {
            channels.last().trySend(load)
        }
    }

    private var showStatus by mutableStateOf(true)

    private fun show(item: UiseViewerItem, loader: UiseImageLoader) {
        compose.setContent {
            UiseTheme(darkTheme = true) {
                zoom = rememberUiseZoomState()
                UiseZoomablePage(item, loader, zoomState = zoom, rotation = rotation, showStatus = showStatus)
            }
        }
        compose.waitForIdle()
    }

    private fun item(width: Int = 2000, height: Int = 1000, placeholder: Int? = Color.RED) =
        UiseViewerItem("a", width, height, placeholder = placeholder?.let { bitmap(it) })

    private val userZoom get() = zoom.contentTransformation.scaleMetadata.userZoom

    /** The smallest rectangle that holds every pixel of [color]. */
    private fun boundsOf(color: Int): IntRect {
        val pixels = compose.onNodeWithTag(UisePageTag).captureToImage().toPixelMap()
        var left = Int.MAX_VALUE
        var top = Int.MAX_VALUE
        var right = -1
        var bottom = -1
        for (y in 0 until pixels.height) {
            for (x in 0 until pixels.width) {
                val pixel = pixels[x, y]
                val matches =
                    kotlin.math.abs(pixel.red - Color.red(color) / 255f) < 0.1f &&
                        kotlin.math.abs(pixel.green - Color.green(color) / 255f) < 0.1f &&
                        kotlin.math.abs(pixel.blue - Color.blue(color) / 255f) < 0.1f
                if (matches) {
                    left = minOf(left, x)
                    top = minOf(top, y)
                    right = maxOf(right, x + 1)
                    bottom = maxOf(bottom, y + 1)
                }
            }
        }
        assertTrue("No pixel of the colour $color", right >= 0)
        return IntRect(left, top, right, bottom)
    }

    private fun pinchOut() {
        compose.onNodeWithTag(UisePageTag).performTouchInput {
            pinch(
                start0 = center - Offset(20f, 0f),
                end0 = center - Offset(250f, 0f),
                start1 = center + Offset(20f, 0f),
                end1 = center + Offset(250f, 0f),
            )
        }
        compose.waitForIdle()
    }

    @Test
    fun aSquareThumbnailFillsTheRealSizeOfThePicture() {
        // The picture is 2000 x 1000 and the screen 720 x 1440 pixels: fitted it is 720 x 360.
        show(item(), FakeLoader())

        val bounds = boundsOf(Color.RED)
        assertEquals(720, bounds.width)
        assertEquals(360f, bounds.height.toFloat(), 2f)
    }

    @Test
    fun aPinchZoomsInButNeverBeyondEightTimesTheFit() {
        show(item(), FakeLoader())

        pinchOut()

        assertTrue("$userZoom", userZoom > 2f)
        assertTrue("$userZoom", userZoom <= UiseMaxZoomOverFit + 0.01f)
    }

    @Test
    fun aDoubleTapZoomsInAndTheNextOneFitsAgain() {
        show(item(), FakeLoader())

        compose.onNodeWithTag(UisePageTag).performTouchInput { doubleClick(center) }
        compose.waitForIdle()
        // Filling the height of the screen takes 4 times the fitted size.
        assertEquals(4f, userZoom, 0.05f)

        compose.onNodeWithTag(UisePageTag).performTouchInput { doubleClick(center) }
        compose.waitForIdle()
        assertEquals(1f, userZoom, 0.01f)
    }

    @Test
    fun aQuarterTurnFitsThePictureAgain() {
        show(item(), FakeLoader())
        pinchOut()

        rotation = 90
        compose.waitForIdle()

        assertEquals(1f, userZoom, 0.01f)
        // Turned it is 1000 x 2000 on a 720 x 1440 screen: it fills the screen.
        val bounds = boundsOf(Color.RED)
        assertEquals(720f, bounds.width.toFloat(), 2f)
        assertEquals(1440f, bounds.height.toFloat(), 2f)
    }

    @Test
    fun aBetterPictureKeepsTheZoomOfTheUser() {
        val loader = FakeLoader()
        show(item(), loader)
        pinchOut()
        val before = userZoom

        loader.send(UiseImageLoad.Ready(UiseImageContent.Bitmap(bitmap(Color.GREEN, 200, 100))))
        compose.waitForIdle()

        assertEquals(before, userZoom, 0.01f)
        boundsOf(Color.GREEN)
    }

    /** How many pixels of [color] the page shows. */
    private fun countOf(color: Int): Int {
        val pixels = compose.onNodeWithTag(UisePageTag).captureToImage().toPixelMap()
        var count = 0
        for (y in 0 until pixels.height) {
            for (x in 0 until pixels.width) {
                val pixel = pixels[x, y]
                if (
                    kotlin.math.abs(pixel.red - Color.red(color) / 255f) < 0.1f &&
                        kotlin.math.abs(pixel.green - Color.green(color) / 255f) < 0.1f &&
                        kotlin.math.abs(pixel.blue - Color.blue(color) / 255f) < 0.1f
                ) {
                    count++
                }
            }
        }
        return count
    }

    @Test
    fun aTiledPictureTakesThePlaceOfThePlaceholderFromItsFirstFrame() {
        // A file is drawn in tiles, which apply the zoom themselves: a frame that also lets the zoomable apply it
        // draws the picture smaller and lower than the placeholder it replaces.
        val png =
            java.io.ByteArrayOutputStream().use {
                Bitmap.createBitmap(2000, 1000, Bitmap.Config.ARGB_8888)
                    .apply { eraseColor(Color.GREEN) }
                    .compress(Bitmap.CompressFormat.PNG, 100, it)
                it.toByteArray()
            }
        val loader = FakeLoader()
        show(item(), loader)
        val placeholder = boundsOf(Color.RED)

        compose.mainClock.autoAdvance = false
        loader.send(UiseImageLoad.Ready(UiseImageContent.Bytes(png)))
        // The file is read off the main thread; then every frame counts.
        var frames = 0
        while (countOf(Color.GREEN) == 0) {
            assertTrue("The picture never showed", frames++ < 500)
            Thread.sleep(10)
            compose.mainClock.advanceTimeByFrame()
        }

        assertEquals(placeholder, boundsOf(Color.GREEN))
    }

    @Test
    fun progressIsShownUntilTheFinalPictureArrives() {
        val loader = FakeLoader()
        show(item(), loader)
        // A quick load shows no spinner: it comes only after a while.
        compose.onNodeWithContentDescription("Loading").assertDoesNotExist()
        compose.mainClock.advanceTimeBy(UiseSpinnerDelayMillis)
        compose.onNodeWithContentDescription("Loading").assertExists()

        loader.send(UiseImageLoad.Ready(UiseImageContent.Bitmap(bitmap(Color.BLUE)), isFinal = false))
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Loading").assertExists()

        loader.send(UiseImageLoad.Ready(UiseImageContent.Bitmap(bitmap(Color.GREEN))))
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Loading").assertDoesNotExist()
    }

    @Test
    fun withoutStatusNeitherSpinnerNorFailureShows() {
        showStatus = false
        val loader = FakeLoader()
        show(item(), loader)
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithContentDescription("Loading").assertDoesNotExist()

        loader.send(UiseImageLoad.Failed("No connection"))
        compose.waitForIdle()
        compose.onNodeWithText("No connection").assertDoesNotExist()

        // Once the viewer is open, the failure shows at once.
        showStatus = true
        compose.waitForIdle()
        compose.onNodeWithText("No connection").assertExists()
    }

    @Test
    fun aLoadStillGoingWhenTheViewerHasOpenedShowsItsSpinnerAtOnce() {
        showStatus = false
        show(item(), FakeLoader())
        compose.mainClock.advanceTimeBy(UiseSpinnerDelayMillis)
        compose.onNodeWithContentDescription("Loading").assertDoesNotExist()

        showStatus = true
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Loading").assertExists()
    }

    @Test
    fun aFailureOffersARetryThatTheLoaderSeesAsTheUsers() {
        val loader = FakeLoader()
        show(item(), loader)
        assertEquals(listOf(false), loader.calls)

        loader.send(UiseImageLoad.Failed("No connection"))
        compose.waitForIdle()
        compose.onNodeWithText("No connection").assertExists()
        compose.onNodeWithContentDescription("Loading").assertDoesNotExist()

        compose.onNodeWithText("Retry").performClick()
        // The new load starts a frame after the tap, and its spinner a while after that.
        compose.mainClock.advanceTimeBy(UiseSpinnerDelayMillis + 100)

        assertEquals(listOf(false, true), loader.calls)
        compose.onNodeWithText("No connection").assertDoesNotExist()
        compose.onNodeWithContentDescription("Loading").assertExists()
    }

    @Test
    fun aLoaderThatThrowsFails() {
        show(item(), UiseImageLoader { _, _ -> flow { error("broken") } })
        compose.onNodeWithText("The image could not be loaded").assertExists()
    }

    @Test
    fun aLoaderThatEndsWithoutAFinalPictureFails() {
        val loader = FakeLoader()
        show(item(), loader)

        loader.channels.last().close()
        compose.waitForIdle()

        compose.onNodeWithText("The image could not be loaded").assertExists()
    }

    @Test
    fun aFileThatIsNotAnImageFails() {
        val content = UiseImageContent.Bytes(ByteArray(64) { 7 })
        val loader = FakeLoader()
        show(item(placeholder = null), loader)

        loader.send(UiseImageLoad.Ready(content))
        // The file is read off the main thread.
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("The image could not be loaded").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
