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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xxhdpi")
class UiseAlbumTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val photos = List(5) { UiseAlbumSize(1600, 1200) }

    private fun setAlbum(
        sizes: List<UiseAlbumSize>,
        maxVisible: Int = Int.MAX_VALUE,
        direction: LayoutDirection = LayoutDirection.Ltr,
    ) {
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                UiseTheme {
                    Box(modifier = Modifier.width(300.dp)) {
                        UiseAlbum(sizes = sizes, maxVisible = maxVisible) {
                            Box(modifier = Modifier.fillMaxSize().testTag("tile $it"))
                        }
                    }
                }
            }
        }
    }

    @Test
    fun hiddenImagesAreCountedOnTheLastTileShown() {
        setAlbum(photos, maxVisible = 3)
        composeRule.onNodeWithTag("tile 2").assertExists()
        composeRule.onNodeWithTag("tile 3").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("2 more images").assertExists()
    }

    @Test
    fun noCounterWhenEverythingIsShown() {
        setAlbum(photos, maxVisible = 5)
        composeRule.onNodeWithTag("tile 4").assertExists()
        composeRule.onNodeWithContentDescription("more image", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("+", substring = true).assertDoesNotExist()
    }

    @Test
    fun aWideImageTakesTheWholeWidth() {
        setAlbum(listOf(UiseAlbumSize(1600, 900)))
        composeRule.onNodeWithTag("tile 0").assertWidthIsEqualTo(300.dp)
    }

    @Test
    fun tilesFollowTheDirectionOfTheText() {
        // Two portraits side by side: the first one is on the reading side.
        val portraits = List(2) { UiseAlbumSize(900, 1200) }
        setAlbum(portraits, direction = LayoutDirection.Rtl)
        val first = composeRule.onNodeWithTag("tile 0").getUnclippedBoundsInRoot()
        val second = composeRule.onNodeWithTag("tile 1").getUnclippedBoundsInRoot()
        assertEquals(first.top, second.top)
        assertTrue("$first is not right of $second", first.left > second.left)
        composeRule.onNodeWithTag("tile 1").assertLeftPositionInRootIsEqualTo(0.dp)
    }
}
