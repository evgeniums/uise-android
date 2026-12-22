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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UiseTitleWithNoteTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun aRowWithANoteReadsAsOneNode() {
        composeRule.setContent {
            UiseTheme { UiseListRow(title = "Alex Rivera", titleNote = "For work", onClick = {}) }
        }
        composeRule.onNodeWithText("Alex Rivera, For work").assertExists()
    }

    @Test
    fun aBlankNoteIsNotDrawn() {
        composeRule.setContent {
            UiseTheme { UiseListRow(title = "Alex Rivera", titleNote = "  ", onClick = {}) }
        }
        composeRule.onNodeWithText("Alex Rivera").assertExists()
    }

    @Test
    fun aShortLineFitsInItsWidthAndIsNoWiderThanItsText() {
        composeRule.setContent {
            UiseTheme {
                Box(Modifier.width(300.dp)) {
                    UiseTitleWithNote(
                        title = "Alex",
                        note = "Work",
                        style = UiseTheme.typography.material.bodyLarge,
                        titleColor = UiseTheme.colors.onSurface,
                    )
                }
            }
        }
        val bounds = composeRule.onNodeWithText("Alex, Work").getUnclippedBoundsInRoot()
        assertTrue("wider than its text: $bounds", bounds.right - bounds.left < 150.dp)
    }

    @Test
    fun aLongTitleAndALongNoteBothKeepTheirPlaceInANarrowLine() {
        composeRule.setContent {
            UiseTheme {
                Box(Modifier.width(200.dp)) {
                    UiseTitleWithNote(
                        title = "A very long name of an identity that has no end",
                        note = "A very long note of an identity that has no end",
                        style = UiseTheme.typography.material.bodyLarge,
                        titleColor = UiseTheme.colors.onSurface,
                    )
                }
            }
        }
        // The line is filled up to its width and not past it.
        composeRule.onNodeWithText("A very long name of an identity that has no end, A very long note of an identity that has no end")
            .assertWidthIsAtLeast(190.dp)
            .getUnclippedBoundsInRoot()
            .let { assertTrue("past the line: $it", it.right - it.left <= 200.dp) }
    }
}
