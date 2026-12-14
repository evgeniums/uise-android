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

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class UisePickVisualsTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val contract = UisePickVisuals()

    private fun intent(remaining: Int) = contract.createIntent(context, remaining)

    @Test
    fun thePickerIsToldHowManyStillFit() {
        assertEquals(MediaStore.ACTION_PICK_IMAGES, intent(5).action)
        assertEquals(5, intent(5).getIntExtra(MediaStore.EXTRA_PICK_IMAGES_MAX, -1))
    }

    @Test
    fun forOneMoreItAsksForOne() {
        assertEquals(MediaStore.ACTION_PICK_IMAGES, intent(1).action)
        assertFalse(intent(1).hasExtra(MediaStore.EXTRA_PICK_IMAGES_MAX))
    }

    @Test
    fun withoutALimitThePlatformsOwnApplies() {
        assertEquals(MediaStore.getPickImagesMaxLimit(), intent(Int.MAX_VALUE).getIntExtra(MediaStore.EXTRA_PICK_IMAGES_MAX, -1))
    }

    @Test
    fun oneAnswerIsReadLikeSeveral() {
        val uri = Uri.parse("content://media/1")

        assertEquals(listOf(uri), contract.parseResult(Activity.RESULT_OK, Intent().setData(uri)))
        assertEquals(emptyList<Uri>(), contract.parseResult(Activity.RESULT_CANCELED, null))
    }
}
