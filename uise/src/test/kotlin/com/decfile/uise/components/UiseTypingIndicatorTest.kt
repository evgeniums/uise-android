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

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseMotion
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class UiseTypingIndicatorTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun bumpStartsAtTheFirstDot() {
        assertEquals(1f, typingDotBump(0f, 0), 1e-6f)
        assertEquals(0f, typingDotBump(0f, 1), 1e-6f)
        assertEquals(0f, typingDotBump(0f, 2), 1e-6f)
    }

    @Test
    fun bumpTravelsToTheNextDotAThirdOfACycleLater() {
        assertEquals(0f, typingDotBump(1f / 3f, 0), 1e-6f)
        assertEquals(1f, typingDotBump(1f / 3f, 1), 1e-6f)
        assertEquals(1f, typingDotBump(2f / 3f, 2), 1e-6f)
    }

    @Test
    fun betweenTwoDotsBothAreLiftedAndSoftlyOff() {
        assertEquals(0.25f, typingDotBump(0.5f / 3f, 0), 1e-6f)
        assertEquals(0.25f, typingDotBump(0.5f / 3f, 1), 1e-6f)
    }

    @Test
    fun nothingIsLiftedAtTheEndOfTheCycle() {
        (0 until 3).forEach { assertEquals(0f, typingDotBump(1f, it), 1e-6f) }
    }

    @Test
    fun theDirectionIsThatOfTheFirstLetter() {
        assertEquals(false, isRightToLeftText("Anna is typing"))
        assertEquals(true, isRightToLeftText("\u0645\u062D\u0645\u062F \u064A\u0643\u062A\u0628"))
        assertEquals(true, isRightToLeftText("12 \u05D0abc"))
        assertEquals(null, isRightToLeftText("123 ..."))
    }

    @Test
    fun aScreenReaderHearsTheTextOnly() {
        composeRule.setContent {
            UiseTheme { UiseTypingIndicator("Anna is typing", TextStyle.Default, Color.Blue, phase = 0f) }
        }
        composeRule.onNodeWithText("Anna is typing").assertTextEquals("Anna is typing")
    }

    private fun pixels(tag: String): IntArray {
        val bitmap: Bitmap = composeRule.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        return IntArray(bitmap.width * bitmap.height).also {
            bitmap.getPixels(it, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        }
    }

    @Test
    fun dotsStandStillWithNoLiftedDotWhenAnimationsAreOff() {
        composeRule.setContent {
            Column {
                UiseTheme(motion = UiseMotion(enabled = false)) {
                    UiseTypingDots(Color.Blue, Modifier.size(40.dp, 20.dp).testTag("off"))
                }
                UiseTheme {
                    // the end of a cycle: no dot lifted
                    UiseTypingDots(Color.Blue, Modifier.size(40.dp, 20.dp).testTag("rest"), phase = 1f)
                    UiseTypingDots(Color.Blue, Modifier.size(40.dp, 20.dp).testTag("lifted"), phase = 0f)
                }
            }
        }
        assertEquals(pixels("rest").toList(), pixels("off").toList())
        assertEquals(false, pixels("rest").toList() == pixels("lifted").toList())
    }
}
