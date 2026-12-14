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

package com.decfile.uise.attach

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class UiseSendRulesTest {
    private fun image(width: Int, height: Int, type: String = "image/jpeg") =
        UiseAttachItem(Uri.parse("content://test/1"), "a.jpg", type, 1, width, height)

    @Test
    fun anImageAtTheRatioIsAPhotoAndOverItAFile() {
        val limits = UiseSendLimits(maxImageAspectRatio = 10)

        assertTrue(limits.isPhoto(image(1000, 100)))
        assertTrue(limits.isPhoto(image(100, 1000)))
        assertFalse(limits.isPhoto(image(1001, 100)))
        assertFalse(limits.isPhoto(image(100, 1001)))
    }

    @Test
    fun noRatioMeansAnyShape() {
        assertTrue(UiseSendLimits(maxImageAspectRatio = 0).isPhoto(image(5000, 1)))
    }

    @Test
    fun aHugeRatioDoesNotOverflow() {
        assertTrue(UiseSendLimits(maxImageAspectRatio = Int.MAX_VALUE).isPhoto(image(100_000, 3)))
    }

    @Test
    fun listedTypesOtherTypesAndUndecodedImagesAreFiles() {
        val limits = UiseSendLimits()

        assertFalse(limits.isPhoto(image(10, 10, "image/heic")))
        assertFalse(limits.isPhoto(image(10, 10, "image/tiff")))
        assertFalse(limits.isPhoto(image(10, 10, "video/mp4")))
        assertFalse(limits.isPhoto(image(0, 0)))
        assertTrue(UiseSendLimits(nonImageMimeTypes = emptySet()).isPhoto(image(10, 10, "image/heic")))
    }

    @Test
    fun theTitleSaysWhatIsSent() {
        assertEquals(UiseSendTitle.Empty, uiseSendTitle(0, 0))
        assertEquals(UiseSendTitle.OneImage, uiseSendTitle(1, 1))
        assertEquals(UiseSendTitle.OneFile, uiseSendTitle(1, 0))
        assertEquals(UiseSendTitle.Images, uiseSendTitle(3, 3))
        assertEquals(UiseSendTitle.Files, uiseSendTitle(3, 2))
    }

    @Test
    fun theOptionsFollowTheItems() {
        assertEquals(UiseSendOptionRows(false, false, false, false), uiseSendOptionRows(false, 1))
        assertEquals(UiseSendOptionRows(true, true, false, true), uiseSendOptionRows(true, 1))
        assertEquals(UiseSendOptionRows(false, false, true, true), uiseSendOptionRows(false, 2))
        assertEquals(UiseSendOptionRows(true, true, true, true), uiseSendOptionRows(true, 2))
    }

    @Test
    fun onlyADeclaredAndMissingPermissionIsAsked() {
        assertEquals(UiseCameraStep.AskPermission, uiseCameraStep(declared = true, granted = false))
        assertEquals(UiseCameraStep.Shoot, uiseCameraStep(declared = true, granted = true))
        assertEquals(UiseCameraStep.Shoot, uiseCameraStep(declared = false, granted = false))
    }
}
