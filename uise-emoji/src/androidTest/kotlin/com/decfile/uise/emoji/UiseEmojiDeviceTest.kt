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

package com.decfile.uise.emoji

import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** What only a device can tell: what its emoji font draws, and how long the table takes to read. */
@RunWith(AndroidJUnit4::class)
class UiseEmojiDeviceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun theSystemFontDrawsEmojiButNotAnUnassignedCodePoint() {
        val availability = UiseSystemEmojiAvailability()
        assertTrue(availability.canDraw("👍"))
        assertTrue(availability.canDraw("👍🏿"))
        assertTrue(availability.canDraw("❤️"))
        assertFalse(availability.canDraw("🿽"))
        // Two emoji that no sequence joins would be drawn side by side, which is not one emoji.
        assertFalse(availability.canDraw("🔥\u200D🔥"))
    }

    @Test
    fun mostOfTheTableCanBeOffered() {
        val catalog = UiseEmojiCatalog.loadNow(context)
        val start = SystemClock.elapsedRealtime()
        val drawable = catalog.filtered(UiseSystemEmojiAvailability())
        val filtering = SystemClock.elapsedRealtime() - start

        fun count(of: UiseEmojiCatalog) =
            of.categories()
                .filter { it.id != UiseEmojiCategoryId.Common }
                .sumOf { category -> category.emoji.sumOf { 1 + it.tones.size } }

        Log.i(TAG, "drawable ${count(drawable)} of ${count(catalog)}, filtered in $filtering ms")
        assertTrue("${count(drawable)}", count(drawable) > 3000)
        assertNotNull(drawable.byIconId("thumbsup"))
        assertTrue("filtering took $filtering ms", filtering < 2000)
    }

    @Test
    fun theTableIsReadQuickly() {
        val start = SystemClock.elapsedRealtime()
        val table = context.resources.openRawResource(R.raw.uise_emoji).bufferedReader().use { it.readText() }
        val catalog = UiseEmojiCatalog.parse(table)
        catalog.categories()
        val reading = SystemClock.elapsedRealtime() - start

        Log.i(TAG, "read in $reading ms")
        assertTrue("reading took $reading ms", reading < 300)
    }

    private companion object {
        const val TAG = "UiseEmojiDeviceTest"
    }
}
