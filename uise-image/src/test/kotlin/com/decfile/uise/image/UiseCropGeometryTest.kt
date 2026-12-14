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

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UiseCropGeometryTest {
    private val wide = Size(800f, 400f)
    private val square = Size(300f, 300f)

    private fun assertRect(expected: Rect, actual: Rect) {
        assertEquals("left of $actual", expected.left, actual.left, 0.01f)
        assertEquals("top of $actual", expected.top, actual.top, 0.01f)
        assertEquals("right of $actual", expected.right, actual.right, 0.01f)
        assertEquals("bottom of $actual", expected.bottom, actual.bottom, 0.01f)
    }

    private fun assertInside(view: UiseCropView, image: Size, mask: Size) {
        val picture = uiseTurnedSize(image, view.quarterTurns)
        val rect = uiseCropRect(view, image, mask)
        assertTrue("$rect in $picture", rect.left >= -0.01f && rect.top >= -0.01f)
        assertTrue("$rect in $picture", rect.right <= picture.width + 0.01f)
        assertTrue("$rect in $picture", rect.bottom <= picture.height + 0.01f)
    }

    /** The picture point under a place of the mask, measured from its middle. */
    private fun pointUnder(view: UiseCropView, image: Size, mask: Size, place: Offset): Offset {
        val picture = uiseTurnedSize(image, view.quarterTurns)
        val scale = uiseCropScale(view, image, mask)
        return Offset(view.center.x * picture.width, view.center.y * picture.height) + place / scale
    }

    @Test
    fun thePictureStartsCoveringTheMaskInItsMiddle() {
        assertEquals(0.75f, uiseCoverScale(wide, square), 0f)
        assertRect(Rect(200f, 0f, 600f, 400f), uiseCropRect(UiseCropView(), wide, square))
    }

    @Test
    fun theZoomStaysBetweenCoveringAndEightTimes() {
        assertEquals(1f, uiseClampCrop(UiseCropView(zoom = 0.2f), wide, square).zoom, 0f)
        assertEquals(8f, uiseClampCrop(UiseCropView(zoom = 20f), wide, square).zoom, 0f)
        val out = uiseTransformCrop(UiseCropView(), wide, square, Offset.Zero, Offset.Zero, 0.1f)
        assertEquals(1f, out.zoom, 0f)
        val close = uiseTransformCrop(UiseCropView(zoom = 7f), wide, square, Offset.Zero, Offset.Zero, 3f)
        assertEquals(8f, close.zoom, 0f)
    }

    @Test
    fun panningNeverUncoversTheMask() {
        for (pan in listOf(Offset(10_000f, 10_000f), Offset(-10_000f, -10_000f))) {
            for (zoom in listOf(1f, 3f)) {
                val view = uiseTransformCrop(UiseCropView(zoom = zoom), wide, square, Offset.Zero, pan, 1f)
                assertInside(view, wide, square)
            }
        }
        val right = uiseTransformCrop(UiseCropView(), wide, square, Offset.Zero, Offset(10_000f, 0f), 1f)
        assertRect(Rect(0f, 0f, 400f, 400f), uiseCropRect(right, wide, square))
    }

    @Test
    fun draggingThePictureRightShowsWhatIsOnItsLeft() {
        // 75 mask pixels are 100 picture pixels.
        val view = uiseTransformCrop(UiseCropView(), wide, square, Offset.Zero, Offset(75f, 0f), 1f)
        assertRect(Rect(100f, 0f, 500f, 400f), uiseCropRect(view, wide, square))
    }

    @Test
    fun thePointUnderTheFingersStaysThere() {
        val start = UiseCropView(zoom = 2f, center = Offset(0.4f, 0.6f))
        val focus = Offset(40f, -30f)
        val pan = Offset(12f, 7f)
        val view = uiseTransformCrop(start, wide, square, focus, pan, 1.5f)
        val before = pointUnder(start, wide, square, focus)
        val after = pointUnder(view, wide, square, focus + pan)
        assertEquals(before.x, after.x, 0.01f)
        assertEquals(before.y, after.y, 0.01f)
    }

    @Test
    fun aTurnCarriesThePartUnderTheMaskWithIt() {
        val start = UiseCropView(zoom = 4f, center = Offset(0.25f, 0.25f))
        val turned = uiseTurnCrop(start, wide, square)
        assertEquals(1, turned.quarterTurns)
        // Counterclockwise: what was near the left top is near the left bottom.
        assertEquals(0.25f, turned.center.x, 0.001f)
        assertEquals(0.75f, turned.center.y, 0.001f)
        assertEquals(4f, turned.zoom, 0f)
        val before = uiseCropRect(start, wide, square)
        val after = uiseCropRect(turned, wide, square)
        assertEquals(before.width, after.width, 0.01f)
        assertRect(Rect(before.top, 800f - before.right, before.bottom, 800f - before.left), after)
    }

    @Test
    fun fourTurnsComeBack() {
        val start = UiseCropView(zoom = 3f, center = Offset(0.3f, 0.7f))
        var view = start
        repeat(4) { view = uiseTurnCrop(view, wide, square) }
        assertEquals(start.quarterTurns, view.quarterTurns)
        assertEquals(start.center.x, view.center.x, 0.001f)
        assertEquals(start.center.y, view.center.y, 0.001f)
    }

    @Test
    fun aTurnWithAWideMaskStaysOnThePicture() {
        val mask = Size(320f, 180f)
        var view = UiseCropView(zoom = 1f, center = Offset(1f, 1f))
        repeat(4) {
            view = uiseTurnCrop(view, wide, mask)
            assertInside(view, wide, mask)
        }
    }

    @Test
    fun onlyTheRatioOfTheMaskMatters() {
        val view = UiseCropView(quarterTurns = 1, zoom = 2.5f, center = Offset(0.3f, 0.4f))
        assertRect(
            uiseCropRect(view, wide, Size(160f, 90f)),
            uiseCropRect(view, wide, Size(1920f, 1080f)),
        )
    }

    @Test
    fun aSmallPictureIsEnlargedToCoverTheMask() {
        val small = Size(30f, 20f)
        assertEquals(15f, uiseCoverScale(small, square), 0f)
        assertRect(Rect(5f, 0f, 25f, 20f), uiseCropRect(UiseCropView(), small, square))
    }
}
