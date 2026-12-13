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

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A guard against a search that grows out of hand. The budget of one frame is a matter of the device, which
 * the instrumented test measures.
 */
class AlbumLayoutTimingTest {
    @Test
    fun tenAndTwentyImages() {
        val mix = listOf(size(1600, 900), size(600, 1200), size(1000, 1000), size(1200, 800), size(800, 1200))
        for (mode in UiseAlbumLayoutMode.entries) {
            val options = UiseAlbumLayoutOptions(mode = mode)
            for (count in listOf(10, 20)) {
                val sizes = List(count) { mix[it % mix.size] }
                repeat(200) { uiseAlbumLayout(sizes, options) }
                val runs = 200
                val start = System.nanoTime()
                repeat(runs) { uiseAlbumLayout(sizes, options) }
                val mean = (System.nanoTime() - start) / 1e6 / runs
                println("uiseAlbumLayout() $mode n=$count mean $mean ms")
                assertTrue("$mode n=$count takes $mean ms", mean < 50.0)
            }
        }
    }
}
