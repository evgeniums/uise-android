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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.util.Locale

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class UiseCalendarTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val today = UiseDate(2026, 12, 14)
    private val goTo = UiseCalendarTab(UiseCalendarMode.Day, "Go to date")
    private val clear = UiseCalendarTab(UiseCalendarMode.Range, "Clear history", confirmText = "Clear")

    private val days = mutableListOf<UiseDate>()
    private val ranges = mutableListOf<Pair<UiseDate, UiseDate>>()
    private var closed = 0
    private lateinit var state: UiseCalendarState

    @Composable
    private fun Calendar(
        tabs: List<UiseCalendarTab> = listOf(goTo, clear),
        initialTab: Int = 0,
        maxDate: UiseDate = today,
        minDate: UiseDate? = UiseDate(2025, 3, 10),
        initialMonth: UiseDate = today,
    ) {
        UiseTheme {
            state = rememberUiseCalendarState(maxDate, minDate, initialMonth, initialTab)
            UiseCalendar(
                state = state,
                tabs = tabs,
                onDayPicked = { days += it },
                onRangeConfirmed = { from, to -> ranges += from to to },
                onClose = { closed++ },
                today = today,
                locale = Locale.US,
            )
        }
    }

    private fun show(
        tabs: List<UiseCalendarTab> = listOf(goTo, clear),
        initialTab: Int = 0,
        maxDate: UiseDate = today,
        minDate: UiseDate? = UiseDate(2025, 3, 10),
        initialMonth: UiseDate = today,
    ) = composeRule.setContent { Calendar(tabs, initialTab, maxDate, minDate, initialMonth) }

    /** The name a screen reader has for a day of December 2026. */
    private fun day(day: Int): String {
        val date = UiseDate(2026, 12, day)
        val name = UiseCalendarLocale(Locale.US).fullDate(date)
        return if (date == today) "Today, $name" else name
    }

    private fun dayNode(day: Int) = composeRule.onNodeWithContentDescription(day(day))

    private fun tap(vararg tapped: Int) = tapped.forEach { dayNode(it).performClick() }

    private fun confirm() = composeRule.onNodeWithText("Clear")

    private fun previous() = composeRule.onNodeWithContentDescription("Previous month")

    private fun next() = composeRule.onNodeWithContentDescription("Next month")

    private fun month(title: String) = composeRule.onNodeWithText(title)

    private val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    @Test
    fun aTapOnADayPicksIt() {
        show()
        tap(9)
        composeRule.runOnIdle {
            assertEquals(listOf(UiseDate(2026, 12, 9)), days)
            assertEquals(emptyList<Any>(), ranges)
        }
    }

    @Test
    fun todayCanBePickedAndNothingAfterIt() {
        show()
        dayNode(15).assertIsNotEnabled().performClick()
        composeRule.runOnIdle { assertEquals(emptyList<Any>(), days) }
        dayNode(14).assertIsEnabled().performClick()
        composeRule.runOnIdle { assertEquals(listOf(today), days) }
    }

    @Test
    fun nothingBeforeTheFirstDayCanBePicked() {
        show(minDate = UiseDate(2026, 12, 3))
        dayNode(2).assertIsNotEnabled().performClick()
        dayNode(3).assertIsEnabled()
        composeRule.runOnIdle { assertEquals(emptyList<Any>(), days) }
    }

    @Test
    fun oneTapIsAlreadyARangeOfOneDayToConfirm() {
        show(initialTab = 1)
        confirm().assertIsNotEnabled()
        month("Select days").assertExists()
        tap(9)
        confirm().assertIsEnabled().performClick()
        composeRule.runOnIdle {
            assertEquals(listOf(UiseDate(2026, 12, 9) to UiseDate(2026, 12, 9)), ranges)
            assertEquals(emptyList<Any>(), days)
        }
    }

    @Test
    fun aSecondTapEndsTheRangeInEitherOrder() {
        show(initialTab = 1)
        tap(12, 9)
        dayNode(10).assertIsSelected()
        dayNode(13).assertIsNotSelected()
        composeRule.onNodeWithText("Dec 9").assertExists()
        composeRule.onNodeWithText("Dec 12, 2026").assertExists()
        confirm().performClick()
        composeRule.runOnIdle { assertEquals(listOf(UiseDate(2026, 12, 9) to UiseDate(2026, 12, 12)), ranges) }
    }

    @Test
    fun aSecondTapOnTheSameDayCancels() {
        show(initialTab = 1)
        tap(9, 9)
        dayNode(9).assertIsNotSelected()
        confirm().assertIsNotEnabled()
        month("Select days").assertExists()
    }

    @Test
    fun theCloseButtonConfirmsNothing() {
        show(initialTab = 1)
        tap(9, 12)
        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.runOnIdle {
            assertEquals(1, closed)
            assertEquals(emptyList<Any>(), ranges)
        }
    }

    @Test
    fun switchingTheTabDropsTheRange() {
        show(initialTab = 1)
        tap(9, 12)
        composeRule.onNodeWithText("Go to date").performClick()
        dayNode(10).assertIsNotSelected()
        composeRule.onNodeWithText("Clear history").performClick()
        dayNode(10).assertIsNotSelected()
        confirm().assertIsNotEnabled()
    }

    @Test
    fun theTabAskedForIsOpen() {
        show(initialTab = 1)
        composeRule.onNodeWithText("Clear history").assertIsSelected()
        composeRule.onNodeWithText("Go to date").assertIsNotSelected()
    }

    @Test
    fun oneTabIsAHeadingWithoutATabRow() {
        show(tabs = listOf(clear))
        composeRule.onNode(isTab).assertDoesNotExist()
        composeRule.onNodeWithText("Clear history").assertExists()
        confirm().assertExists()
    }

    @Test
    fun withoutARangeThereIsNoFooter() {
        show(tabs = listOf(goTo))
        composeRule.onNodeWithText("Select days").assertDoesNotExist()
        composeRule.onNodeWithText("Clear").assertDoesNotExist()
    }

    @Test
    fun theDayTabKeepsTheRoomOfTheFooterAndShowsNoneOfIt() {
        show()
        val weekOfDays = dayNode(9).getBoundsInRoot()
        composeRule.onNodeWithText("Select days").assertDoesNotExist()
        confirm().assertDoesNotExist()
        composeRule.onNodeWithText("Clear history").performClick()
        confirm().assertExists()
        assertEquals(weekOfDays, dayNode(9).getBoundsInRoot())
    }

    @Test
    fun aDayIsATargetOf48Dp() {
        show()
        dayNode(9).assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun theArrowsStopAtTheMonthsOfTheLimits() {
        show(minDate = UiseDate(2026, 11, 20))
        month("December 2026").assertExists()
        next().assertIsNotEnabled()
        previous().assertIsEnabled().performClick()
        month("November 2026").assertExists()
        previous().assertIsNotEnabled()
        next().assertIsEnabled().performClick()
        month("December 2026").assertExists()
    }

    @Test
    fun aSwipeChangesTheMonth() {
        show()
        dayNode(9).performTouchInput { swipeRight(startX = 0f, endX = 800f) }
        month("November 2026").assertExists()
        composeRule.onNodeWithContentDescription("Monday, November 9, 2026").performTouchInput {
            swipeLeft(startX = 0f, endX = -800f)
        }
        month("December 2026").assertExists()
    }

    @Test
    fun theMonthTitleOpensTheMonthsAndOneTapGoesToAny() {
        show()
        month("December 2026").performClick()
        dayNode(9).assertDoesNotExist()
        previous().assertIsNotEnabled()
        next().assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("December 2026").assertIsSelected()
        composeRule.onNodeWithContentDescription("April 2026").performClick()
        month("April 2026").assertExists()
        composeRule.onNodeWithContentDescription("Thursday, April 9, 2026").assertExists()
    }

    @Test
    fun theMonthTitleClosesTheMonthsAgain() {
        show()
        month("December 2026").performClick()
        month("December 2026").performClick()
        dayNode(9).assertExists()
    }

    @Test
    fun monthsOutsideTheLimitsCannotBeChosen() {
        show(minDate = UiseDate(2026, 3, 10))
        month("December 2026").performClick()
        composeRule.onNodeWithContentDescription("February 2026").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("March 2026").assertIsEnabled()
    }

    @Test
    fun aDateOfTheSummaryShowsItsMonth() {
        show(initialTab = 1)
        previous().performClick()
        composeRule.onNodeWithContentDescription("Monday, November 30, 2026").performClick()
        next().performClick()
        tap(2)
        composeRule.onNodeWithText("Nov 30").performClick()
        month("November 2026").assertExists()
        composeRule.onNodeWithText("Dec 2, 2026").performClick()
        month("December 2026").assertExists()
    }

    @Test
    fun aMonthOutsideTheLimitsOpensTheNearestOne() {
        show(initialMonth = UiseDate(2030, 5, 1))
        month("December 2026").assertExists()
    }

    @Test
    fun theStateIsKeptWhenTheScreenIsMadeAgain() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { Calendar() }
        composeRule.onNodeWithText("Clear history").performClick()
        previous().performClick()
        composeRule.onNodeWithContentDescription("Monday, November 30, 2026").performClick()
        month("November 2026").performClick()
        restoration.emulateSavedInstanceStateRestore()
        composeRule.onNodeWithText("Clear history").assertIsSelected()
        composeRule.onNodeWithContentDescription("November 2026").assertIsSelected()
        composeRule.runOnIdle {
            assertEquals(UiseDate(2026, 11, 30), state.rangeFrom)
            assertEquals(UiseDate(2026, 11, 30), state.rangeTo)
        }
        // Still the first tap of a range: the next one ends it.
        month("November 2026").performClick()
        next().performClick()
        tap(2)
        composeRule.runOnIdle { assertEquals(UiseDate(2026, 12, 2), state.rangeTo) }
    }

    @Test
    fun newLimitsKeepTheMonthAndCutTheRange() {
        var minDate by mutableStateOf(UiseDate(2025, 3, 10))
        composeRule.setContent { Calendar(initialTab = 1, minDate = minDate) }
        tap(9, 12)
        minDate = UiseDate(2026, 12, 11)
        month("December 2026").assertExists()
        composeRule.runOnIdle {
            assertEquals(UiseDate(2026, 12, 11), state.rangeFrom)
            assertEquals(UiseDate(2026, 12, 12), state.rangeTo)
        }
        previous().assertIsNotEnabled()
    }

    @Test
    fun theSheetConfirmsNothingWhenItIsDismissed() {
        composeRule.setContent { Sheet() }
        tap(9, 12)
        // A tap outside: at the top of the scrim, the rest of which the sheet covers.
        composeRule.onNodeWithContentDescription("Close sheet").performTouchInput { click(Offset(width / 2f, 8f)) }
        composeRule.waitForIdle()
        composeRule.runOnIdle {
            assertEquals(1, closed)
            assertEquals(emptyList<Any>(), ranges)
        }
    }

    @Test
    fun theSheetConfirmsNothingOnBack() {
        composeRule.setContent { Sheet() }
        tap(9, 12)
        @Suppress("DEPRECATION") // The dialog of the sheet hands it to its back dispatcher.
        composeRule.runOnIdle { ShadowDialog.getLatestDialog().onBackPressed() }
        composeRule.waitForIdle()
        composeRule.runOnIdle {
            assertEquals(1, closed)
            assertEquals(emptyList<Any>(), ranges)
        }
    }

    @Test
    fun theCloseButtonOfTheSheetDismissesIt() {
        composeRule.setContent { Sheet() }
        tap(9)
        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.runOnIdle {
            assertEquals(1, closed)
            assertEquals(emptyList<Any>(), ranges)
        }
    }

    @Test
    fun theSheetConfirmsARange() {
        composeRule.setContent { Sheet() }
        tap(9, 12)
        confirm().performClick()
        composeRule.runOnIdle {
            assertEquals(listOf(UiseDate(2026, 12, 9) to UiseDate(2026, 12, 12)), ranges)
            assertEquals(0, closed)
        }
    }

    @Test
    fun aSheetComposedAnewStartsOver() {
        var open by mutableStateOf(true)
        composeRule.setContent { if (open) Sheet() }
        tap(9)
        open = false
        composeRule.waitForIdle()
        open = true
        dayNode(9).assertIsNotSelected()
        confirm().assertIsNotEnabled()
    }

    @Composable
    private fun Sheet() {
        UiseTheme {
            UiseCalendarSheet(
                tabs = listOf(goTo, clear),
                maxDate = today,
                onDayPicked = { days += it },
                onRangeConfirmed = { from, to -> ranges += from to to },
                onDismiss = { closed++ },
                initialTab = 1,
                today = today,
                locale = Locale.US,
            )
        }
    }
}
