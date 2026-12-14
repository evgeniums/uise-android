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
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.IntSize
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.sample.SampleImages
import com.decfile.uise.theme.UiseTheme
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xhdpi")
class UiseImageCropperTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val results = mutableListOf<UiseCropResult>()
    private lateinit var state: UiseCropState

    /** 800 × 600, in four colours: red, green, blue, yellow. */
    private val quadrants = UiseImageContent.Bitmap(SampleImages.quadrants(800, 600).asImageBitmap())

    @Composable
    private fun Cropper(content: UiseImageContent, output: IntSize, shape: UiseCropShape) {
        UiseTheme {
            state = rememberUiseCropState()
            UiseImageCropper(content, output, onResult = { results.add(it) }, shape = shape, state = state)
        }
    }

    private fun show(
        content: UiseImageContent = quadrants,
        output: IntSize = IntSize(200, 200),
        shape: UiseCropShape = UiseCropShape.Circle,
    ) {
        compose.setContent { Cropper(content, output, shape) }
        compose.waitForIdle()
    }

    private fun picture() = compose.onNodeWithTag(UiseCropPictureTag)

    private fun spread(from: Float, to: Float, at: Offset = Offset.Zero) {
        picture().performTouchInput {
            val middle = center + at
            pinch(
                middle - Offset(from, 0f),
                middle - Offset(to, 0f),
                middle + Offset(from, 0f),
                middle + Offset(to, 0f),
            )
        }
        compose.waitForIdle()
    }

    private fun drag(by: Offset) {
        picture().performTouchInput { swipe(center, center + by, durationMillis = 400) }
        compose.waitForIdle()
    }

    private fun tapText(text: String) {
        compose.onNodeWithText(text).performClick()
        compose.waitForIdle()
    }

    private fun tapDescription(description: String) {
        compose.onNodeWithContentDescription(description).performClick()
        compose.waitForIdle()
    }

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun awaitResult(): UiseCropResult {
        compose.waitUntil(5_000) { results.isNotEmpty() }
        return results.single()
    }

    /** The part under the mask, in picture pixels, as the state has it. */
    private fun part() = state.bounds!!.let { (image, mask) -> uiseCropRect(state.view, image, mask) }

    private fun assertMaskOnPicture() {
        val part = part()
        val picture = uiseTurnedSize(state.bounds!!.first, state.view.quarterTurns)
        assertTrue("$part", part.left >= -0.5f && part.top >= -0.5f)
        assertTrue("$part", part.right <= picture.width + 0.5f && part.bottom <= picture.height + 0.5f)
    }

    @Test
    fun itStartsCoveringTheMaskFromTheMiddle() {
        show()
        assertEquals(1f, state.zoom, 0f)
        assertEquals(0, state.rotation)
        assertEquals(100f, part().left, 0.5f)
        assertEquals(700f, part().right, 0.5f)
    }

    @Test
    fun aPinchZoomsTowardsTheFingers() {
        show()
        spread(from = 60f, to = 180f, at = Offset(120f, 0f))
        assertTrue("${state.zoom}", state.zoom > 2f)
        assertTrue("${state.view.center}", state.view.center.x > 0.55f)
        assertMaskOnPicture()
    }

    @Test
    fun whereTheFingersAreDecidesWhatStays() {
        show()
        // In the middle of the mask's width, the middle of the picture stays there.
        spread(from = 60f, to = 180f)
        assertEquals(0.5f, state.view.center.x, 0.01f)
        tapText("Reset")
        spread(from = 60f, to = 180f, at = Offset(-120f, 0f))
        assertTrue("${state.view.center}", state.view.center.x < 0.45f)
        assertMaskOnPicture()
    }

    @Test
    fun theZoomStopsAtCoveringAndAtEightTimes() {
        show()
        spread(from = 200f, to = 20f)
        assertEquals(1f, state.zoom, 0f)
        assertMaskOnPicture()
        repeat(4) { spread(from = 20f, to = 300f) }
        assertEquals(8f, state.zoom, 0f)
        assertEquals(75f, part().width, 0.5f)
    }

    @Test
    fun aDragMovesThePictureAndStopsAtItsEdge() {
        show()
        drag(Offset(40f, 0f))
        assertTrue("${part()}", part().left < 100f && part().left > 0f)
        drag(Offset(600f, 300f))
        assertEquals(0f, part().left, 0.5f)
        assertMaskOnPicture()
        drag(Offset(-700f, -700f))
        assertEquals(800f, part().right, 0.5f)
        assertMaskOnPicture()
    }

    @Test
    fun rotateTurnsCounterclockwiseAndKeepsThePartUnderTheMask() {
        show()
        spread(from = 60f, to = 180f, at = Offset(-80f, -40f))
        val before = uiseUnturned(state.view.center, state.view.quarterTurns)
        val zoom = state.zoom
        tapDescription("Rotate")
        assertEquals(270, state.rotation)
        assertEquals(zoom, state.zoom, 0f)
        val after = uiseUnturned(state.view.center, state.view.quarterTurns)
        assertEquals(before.x, after.x, 0.001f)
        assertEquals(before.y, after.y, 0.001f)
        repeat(3) { tapDescription("Rotate") }
        assertEquals(0, state.rotation)
    }

    @Test
    fun aTurnIsAnimatedAndAFingerEndsTheAnimation() {
        show()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("Rotate").performClick()
        compose.mainClock.advanceTimeBy(100)
        val angle = state.pose()!!.angle
        assertTrue("$angle", angle < -1f && angle > -89f)
        picture().performTouchInput { swipe(center, center + Offset(60f, 0f)) }
        compose.mainClock.advanceTimeByFrame()
        assertEquals(-90f, state.pose()!!.angle, 0f)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun resetPutsItBack() {
        show()
        spread(from = 60f, to = 180f, at = Offset(120f, 0f))
        tapDescription("Rotate")
        tapText("Reset")
        assertEquals(1f, state.zoom, 0f)
        assertEquals(0, state.rotation)
        assertEquals(Offset(0.5f, 0.5f), state.view.center)
        assertEquals(0f, state.pose()!!.angle, 0f)
    }

    @Test
    fun aDoubleTapZoomsInAndBack() {
        show()
        picture().performTouchInput { doubleClick(center) }
        compose.waitForIdle()
        assertEquals(2f, state.zoom, 0.01f)
        picture().performTouchInput {
            advanceEventTime(1_000)
            doubleClick(center)
        }
        compose.waitForIdle()
        assertEquals(1f, state.zoom, 0.01f)
    }

    @Test
    fun aScreenReaderCanZoomAndReset() {
        show()
        fun act(label: String) {
            val actions = picture().fetchSemanticsNode().config[SemanticsActions.CustomActions]
            compose.runOnUiThread { actions.single { it.label == label }.action() }
            compose.waitForIdle()
        }
        act("Zoom in")
        assertEquals(1.5f, state.zoom, 0.01f)
        act("Zoom out")
        assertEquals(1f, state.zoom, 0.01f)
        act("Zoom in")
        act("Reset")
        assertEquals(1f, state.zoom, 0f)
    }

    @Test
    fun doneGivesThePartUnderTheMask() {
        show(output = IntSize(160, 90), shape = UiseCropShape.Rectangle)
        // Far to the right and down: what is left under the mask is the left top quarter.
        spread(from = 60f, to = 200f)
        repeat(3) { drag(Offset(600f, 600f)) }
        tapText("Done")
        val bitmap = (awaitResult() as UiseCropResult.Cropped).bitmap
        assertEquals(IntSize(160, 90), IntSize(bitmap.width, bitmap.height))
        val red = SampleImages.QuadrantColors[0]
        for ((x, y) in listOf(2 to 2, 157 to 2, 2 to 87, 157 to 87)) {
            val pixel = bitmap.getPixel(x, y)
            assertTrue("$x,$y ${Integer.toHexString(pixel)}", abs(Color.red(pixel) - Color.red(red)) < 24)
            assertTrue("$x,$y ${Integer.toHexString(pixel)}", abs(Color.green(pixel) - Color.green(red)) < 24)
        }
    }

    @Test
    fun cancelTheCrossAndBackAreACancel() {
        show()
        tapText("Cancel")
        tapDescription("Close")
        back()
        assertEquals(List(3) { UiseCropResult.Cancelled }, results)
    }

    @Test
    fun thePlaceSurvivesAChangeOfConfiguration() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { Cropper(quadrants, IntSize(200, 200), UiseCropShape.Circle) }
        compose.waitForIdle()
        spread(from = 60f, to = 180f, at = Offset(100f, 60f))
        tapDescription("Rotate")
        val view = state.view
        val first = state

        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertTrue(first !== state)
        assertEquals(view, state.view)
        assertEquals(-90f, state.pose()!!.angle, 0f)
    }

    @Test
    fun aPictureThatCannotBeOpenedSaysSo() {
        show(UiseImageContent.Bytes(ByteArray(64)))
        compose.waitUntil(5_000) {
            compose
                .onAllNodes(hasText("This picture could not be opened"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        compose.onNodeWithText("Done").assertDoesNotExist()
        tapText("Close")
        back()
        assertEquals(2, results.size)
        for (result in results) {
            assertEquals(UiseCropResult.Failed.Reason.Unreadable, (result as UiseCropResult.Failed).reason)
        }
    }

    @Test
    fun aFileIsReadFirstAndThenCanBeTaken() {
        val bytes = ByteArrayOutputStream()
        SampleImages.quadrants(100, 100).compress(Bitmap.CompressFormat.PNG, 100, bytes)
        show(UiseImageContent.Bytes(bytes.toByteArray()))
        compose.waitUntil(5_000) { state.bounds != null }
        compose.onNodeWithText("Done").assertIsEnabled()
        tapText("Done")
        assertTrue(awaitResult() is UiseCropResult.Cropped)
    }

    @Test
    fun whileThePictureIsReadDoneIsOffAndTheSpinnerComesLate() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            UiseTheme {
                UiseCropperScreen(
                    load = UiseCropLoad.Loading,
                    outputSize = IntSize(200, 200),
                    shape = UiseCropShape.Circle,
                    title = "Title",
                    state = rememberUiseCropState(),
                    cutting = false,
                    onCancel = {},
                    onFailed = {},
                    onDone = {},
                )
            }
        }
        compose.mainClock.advanceTimeBy(200)
        val spinner =
            SemanticsMatcher("is the spinner") {
                it.config.getOrElseNullable(SemanticsProperties.ContentDescription) { null } == listOf("Loading")
            }
        compose.onNode(spinner).assertDoesNotExist()
        compose.onNodeWithText("Done").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Rotate").assertIsNotEnabled()
        compose.mainClock.advanceTimeBy(200)
        compose.onNode(spinner).assertExists()
    }

    /**
     * A board of squares of one pixel. A reduced copy of it takes every second pixel and is of one colour, so the
     * squares are on screen only when they were decoded from the source.
     */
    private fun fineBoard(side: Int): UiseImageContent {
        val bytes = ByteArrayOutputStream()
        SampleImages.writeCheckerPng(bytes, side, side, 1, 0x000000, 0xFFFFFF)
        return UiseImageContent.Bytes(bytes.toByteArray())
    }

    /** The darkest and the brightest red of a patch beside the middle of the picture, where no bar lies. */
    private fun patch(): Pair<Int, Int> {
        val screen = picture().captureToImage().asAndroidBitmap()
        var darkest = 255
        var brightest = 0
        for (y in screen.height / 2 - 20 until screen.height / 2 + 20) {
            for (x in screen.width / 2 - 20 until screen.width / 2 + 20) {
                val red = Color.red(screen.getPixel(x, y))
                darkest = minOf(darkest, red)
                brightest = maxOf(brightest, red)
            }
        }
        return darkest to brightest
    }

    private fun awaitSharpCopy() {
        compose.waitUntil(5_000) { state.detail?.view == state.view }
        compose.waitForIdle()
    }

    @Test
    fun zoomedFarIntoALargePictureItIsSharpened() {
        show(fineBoard(4096))
        compose.waitUntil(5_000) { state.bounds != null }
        repeat(4) { spread(from = 20f, to = 300f) }
        assertEquals(8f, state.zoom, 0f)
        awaitSharpCopy()
        val sharp = state.detail!!
        // An eighth of the source, which is fewer pixels than the mask has: the copy is not made larger.
        assertEquals(512, sharp.image.width)
        val (darkest, brightest) = patch()
        assertTrue("$darkest..$brightest", darkest < 70 && brightest > 185)

        // It is for one place only: after a movement another one is made.
        drag(Offset(120f, 60f))
        awaitSharpCopy()
        assertTrue(state.detail !== sharp)
    }

    @Test
    fun theSharpCopyLeavesNoLineAroundIt() {
        val white = ImageBitmap(100, 100)
        Canvas(white).drawRect(0f, 0f, 100f, 100f, Paint().apply { color = androidx.compose.ui.graphics.Color.White })
        val screen = ImageBitmap(120, 120)
        // A mask seldom lies on whole pixels.
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(screen), Size(120f, 120f)) {
            drawRect(androidx.compose.ui.graphics.Color.White)
            drawDetail(white, Rect(10.4f, 10.4f, 110.4f, 110.4f))
        }
        val pixels = screen.asAndroidBitmap()
        for (at in 8 until 113) {
            assertEquals("column 60, row $at", Color.WHITE, pixels.getPixel(60, at))
            assertEquals("row 60, column $at", Color.WHITE, pixels.getPixel(at, 60))
        }
    }

    @Test
    fun aMovementHidesTheSharpCopyAtOnce() {
        show(fineBoard(4096))
        compose.waitUntil(5_000) { state.bounds != null }
        repeat(4) { spread(from = 20f, to = 300f) }
        awaitSharpCopy()
        compose.mainClock.autoAdvance = false
        drag(Offset(120f, 60f))
        compose.mainClock.advanceTimeByFrame()
        assertEquals(null, state.detail)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun aPictureShownAsItIsNeedsNoSharpCopy() {
        show()
        repeat(4) { spread(from = 20f, to = 300f) }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        assertEquals(null, state.detail)
    }

    @Test
    fun theDialogShowsTheScreenAndReports() {
        compose.setContent {
            UiseTheme { UiseImageCropperDialog(quadrants, IntSize(200, 200), onResult = { results.add(it) }) }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Move and scale").assertExists()
        tapText("Done")
        val bitmap = (awaitResult() as UiseCropResult.Cropped).bitmap
        assertEquals(IntSize(200, 200), IntSize(bitmap.width, bitmap.height))
    }

    @Test
    fun aCircleNeedsASquareOutput() {
        assertThrows(IllegalArgumentException::class.java) { show(output = IntSize(160, 90)) }
    }
}
