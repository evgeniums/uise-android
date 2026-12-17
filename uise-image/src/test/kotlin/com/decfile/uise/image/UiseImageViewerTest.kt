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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.R as UiseR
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
class UiseImageViewerTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var state: UiseImageViewerState
    private var items by mutableStateOf(listOf<UiseViewerItem>())
    private var hasMoreBefore by mutableStateOf(false)
    private var hasMoreAfter by mutableStateOf(false)
    private val loadMore = mutableListOf<UiseViewerDirection>()

    /** The keys the loader was asked for, in order. It never delivers, so the placeholders stay. */
    private val loaded = mutableListOf<Any>()
    private val loader = UiseImageLoader { item, _ ->
        flow {
            loaded += item.key
            awaitCancellation()
        }
    }

    private val colors = listOf(Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW, Color.CYAN, Color.MAGENTA)

    private fun item(index: Int, group: String? = null) =
        UiseViewerItem(
            key = index,
            width = 2000,
            height = 1000,
            placeholder =
                Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
                    .apply { eraseColor(colors[Math.floorMod(index, colors.size)]) }
                    .asImageBitmap(),
            title = "Item $index",
            subtitle = "12:0$index",
            groupId = group,
        )

    private fun show(
        list: List<UiseViewerItem>,
        start: Any,
        direction: LayoutDirection = LayoutDirection.Ltr,
        totalCount: Long? = null,
        firstPosition: Long = 0,
        stripScope: UiseViewerStripScope = UiseViewerStripScope.Album,
        actions: (UiseViewerItem) -> List<UiseViewerAction> = { emptyList() },
        restoration: StateRestorationTester? = null,
    ) {
        items = list
        val content: @androidx.compose.runtime.Composable () -> Unit = {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                UiseTheme(darkTheme = true) {
                    state = rememberUiseImageViewerState(start)
                    UiseImageViewer(
                        items = items,
                        loader = loader,
                        onDismiss = {},
                        state = state,
                        hasMoreBefore = hasMoreBefore,
                        hasMoreAfter = hasMoreAfter,
                        onLoadMore = { loadMore += it },
                        firstPosition = firstPosition,
                        totalCount = totalCount,
                        actions = actions,
                        stripScope = stripScope,
                    )
                }
            }
        }
        if (restoration != null) restoration.setContent(content) else compose.setContent(content)
        compose.waitForIdle()
    }

    private fun swipe(left: Boolean) {
        compose.onNodeWithTag(UiseViewerTag).performTouchInput { if (left) swipeLeft() else swipeRight() }
        compose.waitForIdle()
    }

    private fun page() = compose.onNodeWithTag(UiseViewerTag)

    /** A single tap; it is told apart from a double tap only once the double-tap timeout has passed. */
    private fun tap() {
        page().performTouchInput { click(center) }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    private fun isColor(pixel: androidx.compose.ui.graphics.Color, color: Int) =
        kotlin.math.abs(pixel.red - Color.red(color) / 255f) < 0.1f &&
            kotlin.math.abs(pixel.green - Color.green(color) / 255f) < 0.1f &&
            kotlin.math.abs(pixel.blue - Color.blue(color) / 255f) < 0.1f

    /** The width of the part of the screen in [color], in a row above the loading indicator in the middle. */
    private fun widthOf(color: Int): Int {
        val pixels = page().captureToImage().toPixelMap()
        val y = pixels.height * 5 / 12
        return (0 until pixels.width).count { x -> isColor(pixels[x, y], color) }
    }

    @Test
    fun swipesGoToTheNextAndPreviousPictureAndStopAtTheEnds() {
        show(List(3) { item(it) }, start = 0)

        swipe(left = true)
        assertEquals(1, state.currentKey)
        swipe(left = true)
        assertEquals(2, state.currentKey)
        swipe(left = true)
        assertEquals(2, state.currentKey)

        repeat(3) { swipe(left = false) }
        assertEquals(0, state.currentKey)
    }

    @Test
    fun rightToLeftTheNextPictureIsToTheLeft() {
        show(List(3) { item(it) }, start = 0, direction = LayoutDirection.Rtl)

        swipe(left = false)

        assertEquals(1, state.currentKey)
    }

    @Test
    fun aPanWhileZoomedDoesNotChangeThePicture() {
        show(List(3) { item(it) }, start = 1)
        page().performTouchInput { doubleClick(center) }
        compose.waitForIdle()

        page().performTouchInput {
            down(center)
            moveBy(androidx.compose.ui.geometry.Offset(-200f, 0f))
            up()
        }
        compose.waitForIdle()

        assertEquals(1, state.currentKey)
    }

    @Test
    fun aPictureThatIsLeftIsShownWholeWhenItComesBack() {
        show(List(3) { item(it) }, start = 0)
        page().performTouchInput { doubleClick(center) }
        compose.waitForIdle()
        // Zoomed in, the picture covers the screen from top to bottom.
        val zoomed = page().captureToImage().toPixelMap()
        assertTrue(isColor(zoomed[zoomed.width / 2, zoomed.height / 4], Color.RED))

        state.select(1)
        compose.waitForIdle()
        state.select(0)
        compose.waitForIdle()

        // Fitted again: 2000 x 1000 on a 720 x 1440 screen, with black above and below.
        assertEquals(720, widthOf(Color.RED))
        val fitted = page().captureToImage().toPixelMap()
        assertTrue(isColor(fitted[fitted.width / 2, fitted.height / 4], Color.BLACK))
    }

    @Test
    fun aTurnIsUndoneWhenThePictureIsLeft() {
        show(List(3) { item(it) }, start = 0)
        compose.onNodeWithContentDescription("Rotate").performClick()
        compose.waitForIdle()
        assertEquals(270, state.rotation)
        // Turned, the picture is 1000 x 2000 and fills the screen.
        val turned = page().captureToImage().toPixelMap()
        assertTrue(isColor(turned[turned.width / 2, turned.height / 4], Color.RED))

        swipe(left = true)
        assertEquals(0, state.rotation)
        swipe(left = false)

        val back = page().captureToImage().toPixelMap()
        assertTrue(isColor(back[back.width / 2, back.height / 4], Color.BLACK))
    }

    @Test
    fun moreIsAskedForOnceAndAgainAfterTenSeconds() {
        hasMoreAfter = true
        show(List(10) { item(it) }, start = 5)
        assertEquals(listOf(UiseViewerDirection.After), loadMore)

        compose.waitForIdle()
        assertEquals(1, loadMore.size)

        compose.mainClock.advanceTimeBy(UiseViewerPaging.RearmMillis + 100)
        compose.waitForIdle()
        assertEquals(2, loadMore.size)

        // The answer: ten more. The picture on screen is now far from the end.
        items = List(20) { item(it) }
        compose.waitForIdle()
        assertEquals(2, loadMore.size)
        assertEquals(5, state.currentKey)
    }

    @Test
    fun picturesAddedBeforeKeepThePictureOnScreen() {
        hasMoreBefore = true
        show(List(10) { item(it + 10) }, start = 12)
        assertEquals(listOf(UiseViewerDirection.Before), loadMore)

        items = List(20) { item(it) }
        compose.waitForIdle()

        assertEquals(12, state.currentKey)
        compose.onNodeWithText("Item 12").assertExists()
        assertTrue(widthOf(colors[0]) > 0)
    }

    @Test
    fun aLoadingPageMovesOnWhenThePicturesArrive() {
        hasMoreAfter = true
        show(List(3) { item(it) }, start = 2)
        swipe(left = true)
        assertEquals(2, state.currentKey)

        items = List(6) { item(it) }
        compose.waitForIdle()

        assertEquals(3, state.currentKey)
    }

    @Test
    fun aLoadingPageWithNoMoreGoesBackToTheLastPicture() {
        hasMoreBefore = true
        show(List(3) { item(it) }, start = 0)
        swipe(left = false)

        hasMoreBefore = false
        compose.waitForIdle()

        assertEquals(0, state.currentKey)
        compose.onNodeWithText("Item 0").assertExists()
    }

    @Test
    fun thePictureTheControlsAndTheTurnSurviveARecreation() {
        val restoration = StateRestorationTester(compose)
        show(List(5) { item(it) }, start = 0, restoration = restoration)
        swipe(left = true)
        swipe(left = true)
        compose.onNodeWithContentDescription("Rotate").performClick()
        tap()
        assertEquals(false, state.controlsVisible)

        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()

        assertEquals(2, state.currentKey)
        assertEquals(false, state.controlsVisible)
        assertEquals(270, state.rotation)
    }

    @Test
    fun aTapHidesAndShowsTheControls() {
        show(List(2) { item(it) }, start = 0)
        compose.onNodeWithText("Item 0").assertExists()

        tap()
        compose.onNodeWithText("Item 0").assertDoesNotExist()

        tap()
        compose.onNodeWithText("Item 0").assertExists()
    }

    @Test
    fun anActionGetsThePictureOnScreen() {
        val clicked = mutableListOf<Pair<String, Any>>()
        val labels = listOf("Share", "Save", "Forward", "Go to message", "Delete")
        show(List(3) { item(it) }, start = 0, actions = { _ ->
            labels.map { label -> UiseViewerAction(UiseR.drawable.uise_ic_x, label) { clicked += label to it.key } }
        })
        swipe(left = true)

        compose.onNodeWithContentDescription("Share").performClick()
        compose.onNodeWithContentDescription("Go to message").assertDoesNotExist()
        compose.onNodeWithContentDescription("More").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Go to message").performClick()
        compose.waitForIdle()

        assertEquals(listOf("Share" to 1, "Go to message" to 1), clicked)
    }

    @Test
    fun anActionThatIsNotInTheBarGoesIntoTheMenuAndLeavesItsPlaceToTheNext() {
        val clicked = mutableListOf<String>()
        // Save is second, yet not in the bar: the bar takes the next three, and Save heads the menu with what is left.
        val spec = listOf("Share" to true, "Save" to false, "Forward" to true, "Go to message" to true, "Delete" to true)
        show(List(2) { item(it) }, start = 0, actions = { _ ->
            spec.map { (label, inBar) -> UiseViewerAction(UiseR.drawable.uise_ic_x, label, inBar) { clicked += label } }
        })

        compose.onNodeWithContentDescription("Share").assertExists()
        compose.onNodeWithContentDescription("Forward").assertExists()
        compose.onNodeWithContentDescription("Go to message").assertExists()
        compose.onNodeWithContentDescription("Save").assertDoesNotExist()
        compose.onNodeWithContentDescription("Delete").assertDoesNotExist()

        compose.onNodeWithContentDescription("More").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()

        assertEquals(listOf("Save"), clicked)
    }

    @Test
    fun theBarAndTheMenuSplitByTheFlagAndKeepTheOrder() {
        fun action(label: String, inBar: Boolean) = UiseViewerAction(UiseR.drawable.uise_ic_x, label, inBar) {}
        val all = listOf(action("a", true), action("b", false), action("c", true), action("d", true), action("e", true), action("f", false))

        assertEquals(listOf("a", "c", "d"), uiseBarActions(all).map { it.label })
        assertEquals(listOf("b", "e", "f"), uiseMenuActions(all).map { it.label })
    }

    @Test
    fun theStripShowsTheAlbumAndATapSelects() {
        val groups = listOf("a", "a", "b", "b", "b", null)
        show(groups.mapIndexed { i, group -> item(i, group) }, start = 3)
        val thumbnails = compose.onAllNodes(hasAnyAncestor(hasTestTag(UiseStripTag)) and hasClickAction())
        thumbnails.assertCountEquals(3)

        thumbnails[0].performClick()
        compose.waitForIdle()
        assertEquals(2, state.currentKey)

        state.select(5)
        compose.waitForIdle()
        compose.onNodeWithTag(UiseStripTag).assertDoesNotExist()
    }

    @Test
    fun theStripNeverLoadsAPicture() {
        show(List(30) { item(it) }, start = 15, stripScope = UiseViewerStripScope.Continuous)
        compose.onAllNodes(hasAnyAncestor(hasTestTag(UiseStripTag)) and hasClickAction()).fetchSemanticsNodes()

        // Only the pictures within two pages of the one on screen.
        assertEquals((13..17).toSet(), loaded.toSet())
    }

    @Test
    fun theCounterNeedsTheTotal() {
        show(List(5) { item(it) }, start = 2)
        compose.onAllNodesWithText(" of ", substring = true).assertCountEquals(0)
    }

    @Test
    fun theCounterCountsFromTheFirstPosition() {
        show(List(5) { item(it) }, start = 2, totalCount = 500, firstPosition = 100)
        compose.onNodeWithText("103 of 500").assertExists()
    }
}
