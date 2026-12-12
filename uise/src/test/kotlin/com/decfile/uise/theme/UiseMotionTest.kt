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

package com.decfile.uise.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class UiseMotionTest {
    @Test
    fun specsUseTheTokenDurations() {
        val motion = UiseMotion()
        assertEquals(motion.durationShort, motion.short<Float>().durationMillis)
        assertEquals(motion.durationMedium, motion.medium<Float>().durationMillis)
        assertEquals(motion.durationLong, motion.enter<Float>().durationMillis)
        assertEquals(motion.durationMedium, motion.exit<Float>().durationMillis)
    }

    @Test
    fun disabledMotionHasNoDuration() {
        val motion = UiseMotion(enabled = false)
        assertEquals(0, motion.short<Float>().durationMillis)
        assertEquals(0, motion.medium<Float>().durationMillis)
        assertEquals(0, motion.enter<Float>().durationMillis)
        assertEquals(0, motion.exit<Float>().durationMillis)
    }
}
