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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.sample.SampleImages
import com.decfile.uise.theme.UiseTheme
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UiseImageViewerDeviceTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var state: UiseImageViewerState

    /** Whether the middle of the screen is red; the frames of the GIF are red and blue. */
    private fun isRed(): Boolean {
        val pixels = compose.onNodeWithTag(UiseViewerTag).captureToImage().toPixelMap()
        val pixel = pixels[pixels.width / 2, pixels.height / 3]
        return pixel.red > 0.8f && pixel.blue < 0.2f
    }

    @Test
    fun anAnimatedPictureHasAPauseButtonThatStopsIt() {
        val gif = SampleImages.animatedGif(200, 200, listOf(0xFF0000, 0x0000FF), delayMillis = 150)
        val still = UiseViewerItem("still", 200, 200)
        compose.setContent {
            UiseTheme(darkTheme = true) {
                state = rememberUiseImageViewerState("gif")
                UiseImageViewer(
                    items = listOf(UiseViewerItem("gif", 200, 200), still),
                    loader = { item, _ ->
                        val content =
                            if (item.key == "gif") {
                                UiseImageContent.Bytes(gif)
                            } else {
                                UiseImageContent.Bitmap(
                                    android.graphics.Bitmap.createBitmap(4, 4, android.graphics.Bitmap.Config.ARGB_8888)
                                        .apply { eraseColor(Color.GRAY) }
                                        .asImageBitmap()
                                )
                            }
                        flowOf(UiseImageLoad.Ready(content))
                    },
                    onDismiss = {},
                    state = state,
                )
            }
        }
        compose.waitUntil(10_000) {
            compose.onAllNodesWithContentDescription("Pause").fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitUntil(10_000) { isRed() }
        compose.waitUntil(10_000) { !isRed() }

        compose.onNodeWithContentDescription("Pause").performClick()
        compose.waitForIdle()
        assertFalse(state.playing)
        compose.onNodeWithContentDescription("Play").assertExists()
        val frame = isRed()
        repeat(5) {
            Thread.sleep(200)
            assertEquals(frame, isRed())
        }

        // A still picture has no such button.
        state.select("still")
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Play").assertDoesNotExist()
        compose.onNodeWithContentDescription("Pause").assertDoesNotExist()
    }
}
