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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xxhdpi")
class UiseEmojiPickerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val catalog by lazy { testCatalog() }
    private val picked = mutableListOf<UiseEmoji>()

    private fun show(state: UiseEmojiPickerState = UiseEmojiPickerState(), set: UiseEmojiSet = UiseEmojiSet.All) {
        composeRule.setContent {
            UiseTheme { UiseEmojiPanel(state = state, onPick = { picked += it }, set = set, catalog = catalog) }
        }
    }

    private fun cell(section: String, base: String) =
        composeRule.onNodeWithTag(UiseEmojiPickerDefaults.cellTag(section, base))

    private fun tab(title: String) = composeRule.onNodeWithContentDescription(title)

    private fun grid() = composeRule.onNodeWithTag(UiseEmojiPickerDefaults.GridTag)

    private fun search(text: String) = composeRule.onNode(hasSetTextAction()).performTextInput(text)

    private fun tones() = composeRule.onNodeWithTag(UiseEmojiPickerDefaults.TonesTag)

    /** The emoji of the row of recently used ones, from the start to the end. */
    private fun recentRow(): List<String> {
        val prefix = UiseEmojiPickerDefaults.cellTag("recent", "")
        val matcher =
            SemanticsMatcher("a cell of the recent row") {
                it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true
            }
        return composeRule
            .onAllNodes(matcher)
            .fetchSemanticsNodes()
            .sortedBy { it.positionInRoot.x }
            .map { it.config[SemanticsProperties.TestTag].removePrefix(prefix) }
    }

    @Test
    fun aTapPicksAndThePanelStays() {
        val state = UiseEmojiPickerState()
        show(state)

        cell("recent", "👍").performClick()

        composeRule.runOnIdle {
            assertEquals(listOf("👍"), picked.map { it.text })
            assertEquals(listOf("👍"), state.recent)
        }
        cell("recent", "👍").assertIsDisplayed()
    }

    @Test
    fun aTabScrollsToItsSection() {
        show()
        tab("Recently used").assertIsSelected()

        tab("Animals & Nature").performClick()

        composeRule.onNodeWithText("Animals & Nature").assertIsDisplayed()
        tab("Animals & Nature").assertIsSelected()
        tab("Recently used").assertIsNotSelected()
    }

    @Test
    fun aTabJumpsToItsSectionAtOnce() {
        show()
        tab("Objects").performScrollTo()
        // From here on the clock moves only when told to: an animated scroll would still be on its way.
        composeRule.mainClock.autoAdvance = false

        tab("Objects").performClick()
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }

        composeRule.onNodeWithText("Objects").assertIsDisplayed()
    }

    @Test
    fun theSelectedTabFollowsTheScroll() {
        show()

        grid().performScrollToKey(UiseEmojiCategoryId.FoodDrink.name)
        tab("Food & Drink").assertIsSelected()

        grid().performScrollToIndex(0)
        tab("Recently used").assertIsSelected()
    }

    @Test
    fun theLastTabIsSelectedAtTheEndOfTheList() {
        // Few flags are reactions: their section never reaches the top.
        show(set = UiseEmojiSet.Reactions)

        tab("Flags").performScrollTo().performClick()

        tab("Flags").assertIsSelected()
    }

    @Test
    fun aSearchShowsItsResultsAloneAndClearingItBringsTheSectionsBack() {
        show()

        search("thumbs")
        cell("search", "👍").assertIsDisplayed()
        composeRule.onNodeWithText("Most common").assertDoesNotExist()
        tab("Most common").assertDoesNotExist()

        search("zzz")
        composeRule.onNodeWithText("No matching emoji").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Clear").performClick()
        composeRule.onNodeWithText("Most common").assertIsDisplayed()
        composeRule.onNodeWithText("No matching emoji").assertDoesNotExist()
    }

    private fun searchField() = composeRule.onNode(hasSetTextAction())

    @Test
    fun theClearButtonOfTheSearchClosesTheKeyboard() {
        show()
        search("thumbs")
        searchField().assertIsFocused()

        composeRule.onNodeWithContentDescription("Clear").performClick()

        searchField().assertIsNotFocused()
    }

    @Test
    fun deletingTheSearchTextKeepsTheKeyboard() {
        show()
        search("thumbs")

        searchField().performTextClearance()

        searchField().assertIsFocused()
    }

    @Test
    fun thePanelTellsWhenItsSearchFieldHasTheFocus() {
        val focus = mutableListOf<Boolean>()
        composeRule.setContent {
            UiseTheme { UiseEmojiPanel(state = UiseEmojiPickerState(), onPick = {}, catalog = catalog, onSearchFocus = { focus += it }) }
        }
        composeRule.waitForIdle()
        assertEquals(listOf(false), focus.distinct())

        searchField().performClick()
        composeRule.waitForIdle()
        searchField().assertIsFocused()
        assertEquals(true, focus.last())

        grid().performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        assertEquals(false, focus.last())
    }

    @Test
    fun aDragOfTheGridClosesTheKeyboard() {
        show()
        search("hea")

        grid().performTouchInput { swipeUp() }

        searchField().assertIsNotFocused()
    }

    @Test
    fun aTapOnAnEmptyPlaceClosesTheKeyboard() {
        show()
        search("qqqq")

        composeRule.onNodeWithText("No matching emoji").performTouchInput { click() }

        searchField().assertIsNotFocused()
    }

    @Test
    fun theSearchKeyOfTheKeyboardClosesIt() {
        show()
        search("thumbs")

        searchField().performImeAction()

        searchField().assertIsNotFocused()
    }

    @Test
    fun aPickFromTheResultsKeepsTheKeyboard() {
        show()
        search("thumbs")

        cell("search", "👍").performClick()

        searchField().assertIsFocused()
        composeRule.runOnIdle { assertEquals(listOf("👍"), picked.map { it.text }) }
    }

    @Test
    fun aLongPressOffersTheTonesAndTheChosenOneIsRemembered() {
        val state = UiseEmojiPickerState()
        show(state)

        cell("recent", "👍").performTouchInput { longClick() }
        composeRule
            .onAllNodes(hasAnyAncestor(hasTestTag(UiseEmojiPickerDefaults.TonesTag)) and hasClickAction())
            .assertCountEquals(6)
        composeRule.onNodeWithContentDescription("thumbs up, dark skin tone").performClick()

        tones().assertDoesNotExist()
        cell("recent", "👍").performClick()
        composeRule.runOnIdle {
            assertEquals(listOf("👍🏿", "👍🏿"), picked.map { it.text })
            assertEquals(mapOf("👍" to "👍🏿"), state.variants)
        }
    }

    @Test
    fun theSkinToneActionOpensTheTones() {
        show()

        val actions = cell("recent", "👍").fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(listOf("Skin tone"), actions.map { it.label })
        composeRule.runOnIdle { actions.single().action() }

        tones().assertIsDisplayed()
    }

    @Test
    fun aReactionHasNoTones() {
        show(UiseEmojiPickerState(variants = mapOf("👍" to "👍🏿")), UiseEmojiSet.Reactions)

        val config = cell("recent", "👍").fetchSemanticsNode().config
        assertNull(config.getOrNull(SemanticsActions.OnLongClick))
        assertNull(config.getOrNull(SemanticsActions.CustomActions))

        cell("recent", "👍").performClick()
        composeRule.runOnIdle { assertEquals("👍", picked.single().text) }
    }

    @Test
    fun theRecentRowHoldsTheRecentOnesAndThenTheBasicOnes() {
        show(UiseEmojiPickerState(recent = listOf("🚀", "❤️")))

        // Seven fit this width: the last basic one has no place left.
        assertEquals(listOf("🚀", "❤️", "👍", "😂", "😮", "😢", "🙏"), recentRow())
    }

    @Test
    fun theRowKeepsStillForAPickItShowsAndTakesOneItDoesNot() {
        val state = UiseEmojiPickerState()
        show(state)
        val before = recentRow()

        cell("recent", "😂").performClick()
        composeRule.waitForIdle()
        assertEquals("the pick moved", before, recentRow())
        assertEquals(listOf("😂"), state.recent)

        cell("Common", "😀").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf("😀", "😂"), recentRow().take(2))
    }

    @Test
    fun theStateAndTheSearchSurviveARecreation() {
        val restoration = StateRestorationTester(composeRule)
        lateinit var state: UiseEmojiPickerState
        restoration.setContent {
            UiseTheme {
                state = rememberUiseEmojiPickerState()
                UiseEmojiPanel(state = state, onPick = { picked += it }, catalog = catalog)
            }
        }
        cell("recent", "👍").performTouchInput { longClick() }
        composeRule.onNodeWithContentDescription("thumbs up, dark skin tone").performClick()
        search("thumbs")
        val before = composeRule.runOnIdle { state }

        restoration.emulateSavedInstanceStateRestore()

        composeRule.runOnIdle {
            assertEquals(listOf("👍"), state.recent)
            assertEquals(mapOf("👍" to "👍🏿"), state.variants)
            assert(state !== before)
        }
        composeRule.onNodeWithText("thumbs").assertIsDisplayed()
        cell("search", "👍").performClick()
        composeRule.runOnIdle { assertEquals("👍🏿", picked.last().text) }
    }

    @Test
    fun aPanelWithoutACatalogShowsThatItIsLoading() {
        composeRule.setContent {
            UiseTheme { UiseEmojiPanel(state = UiseEmojiPickerState(), onPick = {}, catalog = null) }
        }

        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).assertIsDisplayed()
        grid().assertDoesNotExist()
    }

    @Test
    fun theSheetStaysOpenAfterAPick() {
        composeRule.setContent {
            UiseTheme {
                UiseEmojiPickerSheet(
                    state = UiseEmojiPickerState(),
                    onPick = { picked += it },
                    onDismiss = {},
                    catalog = catalog,
                )
            }
        }

        cell("recent", "👍").performClick()

        cell("recent", "👍").assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(listOf("👍"), picked.map { it.text }) }
    }

    @Test
    @Config(sdk = [34], qualifiers = "w720dp-h360dp-land-xxhdpi")
    fun theSheetLeavesRoomForTheGridOnAShortScreen() {
        composeRule.setContent {
            UiseTheme {
                UiseEmojiPickerSheet(state = UiseEmojiPickerState(), onPick = {}, onDismiss = {}, catalog = catalog)
            }
        }

        // At least the header of the first section and one row of emoji.
        grid().assertHeightIsAtLeast(96.dp)
    }

    @Test
    fun theReactionBarPicksMarksAndAsksForMore() {
        var more = 0
        composeRule.setContent {
            UiseTheme {
                UiseReactionBar(
                    reactions = uiseQuickReactions(emptyList(), catalog),
                    onPick = { picked += it },
                    onMore = { more++ },
                    selected = setOf("heart"),
                )
            }
        }

        cell("bar", "❤️").assertIsSelected()
        cell("bar", "👍").assertIsNotSelected().performClick()
        composeRule.onNodeWithContentDescription("More reactions").assertIsDisplayed().performClick()

        composeRule.runOnIdle {
            assertEquals(listOf("thumbsup"), picked.map { it.iconId })
            assertEquals(1, more)
        }
    }

    @Test
    fun allReactionsAndTheButtonFitANarrowScreen() {
        val reactions = uiseQuickReactions(emptyList(), catalog)
        composeRule.setContent {
            UiseTheme { Box(Modifier.width(320.dp)) { UiseReactionBar(reactions, {}, {}) } }
        }

        val last = cell("bar", reactions.last().base).assertIsDisplayed().assertWidthIsAtLeast(30.dp)
        val more = composeRule.onNodeWithContentDescription("More reactions").assertIsDisplayed()
        assert(last.getUnclippedBoundsInRoot().right <= more.getUnclippedBoundsInRoot().left)
    }

    @Test
    fun aTabIsCutInHalfWhenNotAllFit() {
        // 348 dp is what a screen of 360 dp leaves: seven tabs and a half.
        assertEquals(348f / 7.5f, uiseTabWidth(348.dp).value, 0.01f)
        assertEquals(UiseEmojiPickerDefaults.CellSize, uiseTabWidth(600.dp))
    }

    @Test
    fun theCatalogIsReadAndFilteredForTheComposition() {
        var seen: UiseEmojiCatalog? = null
        val availability = UiseEmojiAvailability { it != "👍" }
        composeRule.setContent { seen = rememberUiseEmojiCatalog(availability) }

        composeRule.waitUntil(timeoutMillis = 10_000) { seen != null }

        assertNull(seen!!.byIconId("thumbsup"))
        assertNotNull(seen!!.byIconId("heart"))
    }
}
