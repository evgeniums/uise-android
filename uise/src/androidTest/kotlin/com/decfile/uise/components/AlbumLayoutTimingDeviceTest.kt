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

package com.decfile.uise.components

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * An album of 10 and of 20 images is laid out within one frame. The numbers go to logcat under the tag
 * `UiseAlbumTiming`.
 *
 * The test usually runs in a debuggable build, where ART calls `Math.log` the slow way: on an emulator a debug
 * build took about 6 times as long as a release build (20 images: 5.6 ms against 0.9 ms on average).
 */
@RunWith(AndroidJUnit4::class)
class AlbumLayoutTimingDeviceTest {
    @Test
    fun tenAndTwentyImagesWithinAFrame() {
        val mix =
            listOf(
                UiseAlbumSize(1600, 900),
                UiseAlbumSize(600, 1200),
                UiseAlbumSize(1000, 1000),
                UiseAlbumSize(1200, 800),
                UiseAlbumSize(800, 1200),
                UiseAlbumSize(120, 90),
            )
        val failures = ArrayList<String>()
        for (mode in UiseAlbumLayoutMode.entries) {
            val options = UiseAlbumLayoutOptions(mode = mode, maxWidth = 300, devicePixelRatio = 2.75)
            for (count in listOf(10, 20)) {
                val sizes = List(count) { mix[it % mix.size] }
                // The first layout of a message runs before the code is warm.
                val coldStart = System.nanoTime()
                uiseAlbumLayout(sizes, options)
                val cold = (System.nanoTime() - coldStart) / 1e6
                repeat(50) { uiseAlbumLayout(sizes, options) }
                val runs = 200
                var worst = 0.0
                val start = System.nanoTime()
                repeat(runs) {
                    val one = System.nanoTime()
                    uiseAlbumLayout(sizes, options)
                    worst = maxOf(worst, (System.nanoTime() - one) / 1e6)
                }
                val mean = (System.nanoTime() - start) / 1e6 / runs
                val line = "$mode n=$count cold %.2f ms, mean %.2f ms, worst %.2f ms".format(cold, mean, worst)
                Log.i(TAG, line)
                if (mean >= ONE_FRAME_MS) failures.add(line)
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    private companion object {
        const val TAG = "UiseAlbumTiming"
        const val ONE_FRAME_MS = 16.0
    }
}
