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

import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test

class UiseTypographyTest {
    @Test
    fun theMessageStyleIsTheLargeBodyByDefault() {
        val type = UiseTypography()
        assertEquals(type.material.bodyLarge, type.message)
    }

    @Test
    fun aMessageStyleLeavesTheScaleAsItIs() {
        val base = UiseTypography()
        val type = UiseTypography(message = base.message.copy(fontSize = 20.sp))
        assertEquals(20.sp, type.message.fontSize)
        assertEquals(base.material.bodyLarge, type.material.bodyLarge)
        assertEquals(base.caption, type.caption)
    }
}
