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

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiseQrScannerStateTest {
    @Test
    fun permissionStates() {
        fun status(granted: Boolean, asked: Boolean, rationale: Boolean) =
            cameraPermissionStatus(granted, asked, rationale)

        assertEquals(UiseQrScannerStatus.NeedsPermission, status(false, asked = false, rationale = false))
        assertEquals(UiseQrScannerStatus.Rationale, status(false, asked = true, rationale = true))
        // Refused once in an earlier run of the app.
        assertEquals(UiseQrScannerStatus.Rationale, status(false, asked = false, rationale = true))
        assertEquals(UiseQrScannerStatus.Denied, status(false, asked = true, rationale = false))
        assertEquals(UiseQrScannerStatus.Scanning, status(true, asked = true, rationale = false))
        assertEquals(UiseQrScannerStatus.Scanning, status(true, asked = false, rationale = false))
    }

    @Test
    fun aCameraResultIsTakenOnce() {
        val state = UiseQrScannerState(active = true, paused = false)
        assertTrue(state.takeCameraResult())
        assertTrue(state.paused)
        assertFalse(state.takeCameraResult())

        state.resume()
        assertTrue(state.takeCameraResult())
    }

    @Test
    fun aPieceOfSomethingBiggerLeavesTheCameraRunning() {
        val state = UiseQrScannerState(active = true, paused = false)
        assertTrue(state.takeCameraResult(pause = false))
        assertTrue(state.takeCameraResult(pause = false))
        assertFalse(state.paused)

        // the whole then pauses it as an ordinary result does
        assertTrue(state.takeCameraResult())
        assertTrue(state.paused)
        assertFalse(state.takeCameraResult(pause = false))
    }

    @Test
    fun anInactiveScannerTakesNoCameraResult() {
        val state = UiseQrScannerState(active = false, paused = false)
        assertFalse(state.takeCameraResult())
        assertFalse(state.paused)
    }

    @Test
    fun aPickedImagePauses() {
        val state = UiseQrScannerState(active = true, paused = false)
        state.takeImageResult()
        assertFalse(state.takeCameraResult())
    }

    // A frame of 400 x 200 as the sensor delivers it, and a point near its top left corner.
    private val image = Size(400f, 200f)
    private val point = Offset(40f, 10f)

    private fun assertMapped(x: Float, y: Float, degrees: Int, view: Size, mirrored: Boolean = false) {
        val at = mapImageToView(point, image, degrees, mirrored, view)
        assertEquals("x of $degrees", x, at.x, 0.01f)
        assertEquals("y of $degrees", y, at.y, 0.01f)
    }

    @Test
    fun aPointIsTurnedWithTheFrame() {
        // Views of the same shape as the upright frame: nothing is cut.
        assertMapped(40f, 10f, 0, Size(400f, 200f))
        assertMapped(190f, 40f, 90, Size(200f, 400f))
        assertMapped(360f, 190f, 180, Size(400f, 200f))
        assertMapped(10f, 360f, 270, Size(200f, 400f))
        assertMapped(190f, 40f, -270, Size(200f, 400f))
    }

    @Test
    fun theViewIsFilledAndTheRestCut() {
        // A square view of a frame of 200 x 400: scaled by 2, with 200 cut at the top and at the bottom.
        assertMapped(380f, -120f, 90, Size(400f, 400f))
        // A wide frame in a tall view: scaled by 2, with 300 cut at each side.
        assertMapped(-220f, 20f, 0, Size(200f, 400f))
    }

    @Test
    fun aMirroredPreviewMirrorsThePoint() {
        assertMapped(10f, 40f, 90, Size(200f, 400f), mirrored = true)
        assertMapped(360f, 10f, 0, Size(400f, 200f), mirrored = true)
    }
}
