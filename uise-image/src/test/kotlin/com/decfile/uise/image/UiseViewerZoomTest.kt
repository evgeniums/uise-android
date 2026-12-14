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

import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Test

class UiseViewerZoomTest {
    private val screen = Size(1000f, 2000f)

    @Test
    fun aWidePictureIsZoomedUntilItFillsTheScreen() {
        // Fitted it is 1000 x 250; filling the height needs 8 times that.
        assertEquals(8f, uiseDoubleTapZoom(screen, Size(4000f, 1000f)), 0.001f)
        // Fitted it is 1000 x 500, and 4 times fills the height.
        assertEquals(4f, uiseDoubleTapZoom(screen, Size(2000f, 1000f)), 0.001f)
    }

    @Test
    fun aPictureOfTheScreensShapeIsStillZoomed() {
        assertEquals(UiseMinDoubleTapZoom, uiseDoubleTapZoom(screen, Size(500f, 1000f)), 0.001f)
    }

    @Test
    fun theZoomNeverExceedsTheLimit() {
        assertEquals(UiseMaxZoomOverFit, uiseDoubleTapZoom(screen, Size(40000f, 100f)), 0.001f)
    }

    @Test
    fun anUnknownSizeGetsTheLeastZoom() {
        assertEquals(UiseMinDoubleTapZoom, uiseDoubleTapZoom(Size.Zero, Size(10f, 10f)), 0.001f)
        assertEquals(UiseMinDoubleTapZoom, uiseDoubleTapZoom(screen, Size.Zero), 0.001f)
    }
}
