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

import android.graphics.Color
import android.os.Debug
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.decfile.uise.sample.SampleImages
import com.decfile.uise.theme.UiseTheme
import java.io.File
import kotlinx.coroutines.flow.flowOf
import me.saket.telephoto.subsamplingimage.SubSamplingImageState
import me.saket.telephoto.zoomable.ZoomableState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** What needs a real decoder: tiling a huge picture and playing an animated one. */
@RunWith(AndroidJUnit4::class)
class UiseZoomablePageDeviceTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var zoom: ZoomableState
    private var tiled: SubSamplingImageState? = null

    private fun show(item: UiseViewerItem, content: UiseImageContent) {
        compose.setContent {
            UiseTheme(darkTheme = true) {
                zoom = rememberUiseZoomState()
                UiseZoomablePage(
                    item = item,
                    loader = { _, _ -> flowOf(UiseImageLoad.Ready(content)) },
                    zoomState = zoom,
                    onTiledState = { tiled = it },
                )
            }
        }
    }

    /** The share of the pixels in the middle of the page that are of one of the [colors]. */
    private fun shareOf(vararg colors: Int): Float {
        val pixels = compose.onNodeWithTag(UisePageTag).captureToImage().toPixelMap()
        var matches = 0
        var total = 0
        for (y in pixels.height / 2 - 100 until pixels.height / 2 + 100) {
            for (x in pixels.width / 2 - 100 until pixels.width / 2 + 100) {
                val pixel = pixels[x, y]
                total++
                if (colors.any {
                        kotlin.math.abs(pixel.red - Color.red(it) / 255f) < 0.2f &&
                            kotlin.math.abs(pixel.green - Color.green(it) / 255f) < 0.2f &&
                            kotlin.math.abs(pixel.blue - Color.blue(it) / 255f) < 0.2f
                    }
                ) {
                    matches++
                }
            }
        }
        return matches.toFloat() / total
    }

    @Test
    fun aHugePictureIsDecodedInTiles() {
        val width = 16000
        val height = 12000
        val directory = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val file = File(directory, "uise-huge.png")
        file.outputStream().buffered().use {
            SampleImages.writeCheckerPng(it, width, height, 512, 0xFF0000, 0x0000FF)
        }
        val before = Debug.getNativeHeapAllocatedSize()

        show(UiseViewerItem("huge", width, height), UiseImageContent.File(file))
        compose.waitUntil(30_000) { tiled?.isImageDisplayedInFullQuality == true }

        // Decoded whole it would take 768 MB.
        val grown = Debug.getNativeHeapAllocatedSize() - before
        assertTrue("The native heap grew by $grown bytes", grown < 300L * 1024 * 1024)
        assertTrue(shareOf(Color.RED, Color.BLUE) > 0.8f)

        compose.onNodeWithTag(UisePageTag).performTouchInput { doubleClick(center) }
        compose.waitForIdle()
        compose.waitUntil(30_000) { tiled?.isImageDisplayedInFullQuality == true }
        val userZoom = zoom.contentTransformation.scaleMetadata.userZoom
        assertTrue("Zoomed only $userZoom times", userZoom > 2f)
        assertTrue(shareOf(Color.RED, Color.BLUE) > 0.9f)
        file.delete()
    }

    @Test
    fun anAnimatedGifChangesItsFrames() {
        val gif = SampleImages.animatedGif(200, 200, listOf(0xFF0000, 0x0000FF), delayMillis = 200)
        show(UiseViewerItem("gif", 200, 200), UiseImageContent.Bytes(gif))

        compose.waitUntil(10_000) { shareOf(Color.RED) > 0.9f }
        compose.waitUntil(10_000) { shareOf(Color.BLUE) > 0.9f }
        compose.waitUntil(10_000) { shareOf(Color.RED) > 0.9f }
    }
}
