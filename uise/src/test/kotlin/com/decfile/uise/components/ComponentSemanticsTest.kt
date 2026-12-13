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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xxhdpi")
class ComponentSemanticsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun listRowReportsClickAndLongClick() {
        var clicks = 0
        var longClicks = 0
        composeRule.setContent {
            UiseTheme { UiseListRow(title = "Row", onClick = { clicks++ }, onLongClick = { longClicks++ }) }
        }
        composeRule.onNodeWithText("Row").assertHeightIsAtLeast(48.dp).performClick()
        composeRule.onNodeWithText("Row").performTouchInput { longClick() }
        composeRule.runOnIdle {
            assertEquals(1, clicks)
            assertEquals(1, longClicks)
        }
    }

    @Test
    fun listRowWithoutHandlersIsNotClickable() {
        composeRule.setContent { UiseTheme { UiseListRow(title = "Row") } }
        composeRule.onNode(hasClickAction()).assertDoesNotExist()
    }

    @Test
    fun clearButtonIsThereOnlyWithTextAndEmptiesTheField() {
        var value by mutableStateOf("")
        composeRule.setContent {
            UiseTheme { UiseSearchField(value = value, onValueChange = { value = it }, placeholder = "Search") }
        }
        composeRule.onNodeWithContentDescription("Clear").assertDoesNotExist()
        value = "Anna"
        composeRule.onNodeWithContentDescription("Clear").performClick()
        composeRule.runOnIdle { assertEquals("", value) }
        composeRule.onNodeWithContentDescription("Clear").assertDoesNotExist()
    }

    @Test
    fun everyLetterCanBePickedByAScreenReaderAlsoWhenShownAsADot() {
        val picked = mutableListOf<String>()
        val letters = ('A'..'Z').map { it.toString() }
        composeRule.setContent {
            UiseTheme { UiseLetterIndex(letters = letters, onSelect = { picked += it }, modifier = Modifier.height(100.dp)) }
        }
        composeRule.onNodeWithContentDescription("C").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.runOnIdle { assertEquals(listOf("C"), picked) }
    }

    @Test
    fun draggingOverTheLetterIndexPicksEachLetterOnce() {
        val picked = mutableListOf<String>()
        composeRule.setContent {
            UiseTheme { UiseLetterIndex(letters = listOf("A", "B", "C", "D"), onSelect = { picked += it }) }
        }
        composeRule.onNodeWithContentDescription("Letter index").performTouchInput {
            swipe(topCenter, bottomCenter.copy(y = bottomCenter.y - 1f), durationMillis = 500)
        }
        composeRule.runOnIdle { assertEquals(listOf("A", "B", "C", "D"), picked) }
    }

    @Test
    fun avatarStackIsOneButtonWithTheCallersDescription() {
        var clicks = 0
        composeRule.setContent {
            UiseTheme {
                UiseAvatarStack(
                    avatars = listOf({ UiseAvatar(name = "Anna") }, { UiseAvatar(name = "Bob") }),
                    count = 5,
                    contentDescription = "Unread elsewhere: 5",
                    onClick = { clicks++ },
                )
            }
        }
        composeRule
            .onNodeWithContentDescription("Unread elsewhere: 5")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithContentDescription("Anna").assertDoesNotExist()
        composeRule.onNodeWithText("5").assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(1, clicks) }
    }

    @Test
    fun badgeOfZeroShowsNothing() {
        composeRule.setContent { UiseTheme { UiseBadge(count = 0) } }
        composeRule.onNodeWithText("0").assertDoesNotExist()
    }

    @Test
    fun abbreviatedBadgeIsReadAsItsExactNumber() {
        composeRule.setContent { UiseTheme { UiseBadge(count = 1_234) } }
        composeRule.onNodeWithContentDescription("1,234").assertExists()
    }

    // Native graphics: without it Robolectric does not measure text.
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun badgeOnANarrowAnchorKeepsItsWholeCount() {
        composeRule.setContent { UiseTheme { Box(Modifier.width(24.dp)) { UiseBadge(count = 250) } } }
        composeRule.onNodeWithText("250").assertWidthIsAtLeast(16.dp)
    }

    @Test
    fun callBarIsOneButton() {
        var clicks = 0
        composeRule.setContent {
            UiseTheme { UiseCallBar("Maria", "02:15", "Return", onClick = { clicks++ }) }
        }
        composeRule.onNodeWithText("Maria").assertHeightIsAtLeast(48.dp).performClick()
        composeRule.runOnIdle { assertEquals(1, clicks) }
    }
}
