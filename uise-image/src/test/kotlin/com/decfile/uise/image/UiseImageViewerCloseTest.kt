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
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseMotion
import com.decfile.uise.theme.UiseTheme
import kotlinx.coroutines.awaitCancellation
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
class UiseImageViewerCloseTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var open by mutableStateOf(true)
    private var dismissed = 0
    private var thumbnail: Rect? = null
    private var origin: () -> Rect? = { thumbnail }

    private val loader = UiseImageLoader { _, _ -> flow { awaitCancellation() } }

    private val items =
        List(2) {
            UiseViewerItem(
                key = it,
                width = 2000,
                height = 1000,
                placeholder =
                    Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }.asImageBitmap(),
                title = "Item $it",
            )
        }

    /** A white thumbnail in the top left corner, and the viewer over it while [open]. */
    private fun show(motion: UiseMotion = UiseMotion()) {
        compose.setContent {
            UiseTheme(darkTheme = true, motion = motion) {
                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier.size(50.dp)
                            .background(androidx.compose.ui.graphics.Color.White)
                            .onGloballyPositioned { thumbnail = it.uiseScreenBounds() }
                    )
                    if (open) {
                        UiseImageViewer(
                            items = items,
                            loader = loader,
                            onDismiss = {
                                dismissed++
                                open = false
                            },
                            originBounds = { origin() },
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun page() = compose.onNodeWithTag(UiseViewerTag)

    private fun isRedAt(x: Int, y: Int): Boolean {
        val pixel = compose.onRoot().captureToImage().toPixelMap()[x, y]
        return pixel.red > 0.8f && pixel.green < 0.2f && pixel.blue < 0.2f
    }

    @Test
    fun aSwipeDownCloses() {
        show()
        page().performTouchInput { swipeDown(startY = centerY, endY = bottom, durationMillis = 200) }
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()

        assertEquals(1, dismissed)
    }

    @Test
    fun aShortDragSpringsBack() {
        show()
        page().performTouchInput {
            down(center)
            moveBy(Offset(0f, 40f), delayMillis = 100)
            moveBy(Offset(0f, 40f), delayMillis = 100)
            up()
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()

        assertEquals(0, dismissed)
        assertTrue(isRedAt(360, 600))
        compose.onNodeWithContentDescription("Close").assertExists()
    }

    @Test
    fun aSwipeWhileZoomedDoesNotClose() {
        show()
        page().performTouchInput { doubleClick(center) }
        compose.waitForIdle()

        page().performTouchInput { swipeDown(startY = centerY, endY = bottom, durationMillis = 200) }
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()

        assertEquals(0, dismissed)
    }

    @Test
    fun backCloses() {
        show()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()

        assertEquals(1, dismissed)
    }

    @Test
    fun backWhileItOpensCloses() {
        open = false
        show()
        compose.mainClock.autoAdvance = false

        // Back as soon as the viewer is there, while the picture moves out of the thumbnail.
        compose.runOnUiThread {
            open = true
            Snapshot.sendApplyNotifications()
        }
        repeat(5) {
            if (compose.onAllNodesWithTag(UiseViewerTag).fetchSemanticsNodes().isEmpty()) {
                compose.mainClock.advanceTimeByFrame()
            }
        }
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.mainClock.advanceTimeBy(2_000)

        assertEquals(1, dismissed)
    }

    @Test
    fun theCloseButtonClosesAfterTheAnimation() {
        show()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("Close").performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        assertEquals(0, dismissed)

        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        assertEquals(1, dismissed)
    }

    /** The bounds of the reddish pixels on screen, or null when there are none. */
    private fun redBounds(): Rect? {
        val pixels = compose.onRoot().captureToImage().toPixelMap()
        var left = Int.MAX_VALUE
        var top = Int.MAX_VALUE
        var right = -1
        var bottom = -1
        for (y in 0 until pixels.height step 4) {
            for (x in 0 until pixels.width step 4) {
                val pixel = pixels[x, y]
                if (pixel.red > 0.3f && pixel.green < 0.2f && pixel.blue < 0.2f) {
                    left = minOf(left, x)
                    top = minOf(top, y)
                    right = maxOf(right, x)
                    bottom = maxOf(bottom, y)
                }
            }
        }
        return if (right < 0) null else Rect(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())
    }

    /** Advances frame by frame until the picture shows, and returns where it is. */
    private fun firstPicture(): Rect {
        repeat(20) {
            compose.mainClock.advanceTimeByFrame()
            redBounds()?.let { return it }
        }
        error("The picture never showed")
    }

    @Test
    fun thePictureGrowsOutOfItsThumbnail() {
        open = false
        show()
        val origin = thumbnail!!
        compose.mainClock.autoAdvance = false

        open = true
        val first = firstPicture()

        // It starts at the thumbnail: within a few pixels of it, far from the fitted picture in the middle.
        assertTrue("$first", first.overlaps(origin))
        assertTrue("$first", first.bottom < origin.bottom + 60f && first.right < origin.right + 60f)

        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        // Fitted: 720 x 360 in the middle, and black where the thumbnail was.
        val fitted = redBounds()!!
        assertEquals(540f, fitted.top, 8f)
        assertEquals(896f, fitted.bottom, 8f)
        assertTrue(!isRedAt(origin.center.x.toInt(), origin.center.y.toInt()))
    }

    @Test
    fun aThumbnailOffScreenMakesItFadeInPlace() {
        open = false
        origin = { Rect(0f, -400f, 100f, -300f) }
        show()
        compose.mainClock.autoAdvance = false

        open = true
        val first = firstPicture()

        // It shows first where it ends, fitted in the middle, and does not come in from above the screen.
        assertEquals(540f, first.top, 8f)
        assertEquals(896f, first.bottom, 8f)
    }

    @Test
    fun withoutAnimationsItOpensAtOnce() {
        open = false
        show(motion = UiseMotion(enabled = false))
        compose.mainClock.autoAdvance = false

        open = true
        val first = firstPicture()

        // The first frame that shows the picture shows it fitted, on a black screen.
        assertEquals(540f, first.top, 8f)
        assertEquals(896f, first.bottom, 8f)
        val corner = compose.onRoot().captureToImage().toPixelMap()[700, 100]
        assertEquals(androidx.compose.ui.graphics.Color.Black, corner)
    }
}
