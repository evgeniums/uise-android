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

package com.decfile.uise.attach

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.SemanticsMatcher
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.R as UiseR
import com.decfile.uise.theme.UiseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UiseAttachSheetExtrasTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val clicks = mutableListOf<String>()
    private val picked = mutableListOf<UiseAttachSource>()

    private fun show(on: Boolean) {
        composeRule.setContent {
            UiseTheme {
                UiseAttachSheetContent(
                    onPick = { picked += it },
                    showCamera = true,
                    message = null,
                    onOpenSettings = null,
                    extras = listOf(UiseAttachExtra("Text formatting", UiseR.drawable.uise_ic_letter_case, { clicks += "format" }, selected = on)),
                )
            }
        }
    }

    @Test
    fun anExtraActionIsATileThatActsOnItsOwn() {
        show(on = false)

        composeRule.onNodeWithText("Text formatting").performClick()

        assertEquals(listOf("format"), clicks)
        assertEquals(emptyList<UiseAttachSource>(), picked)
    }

    @Test
    fun anExtraThatIsOnIsToldToTheScreenReader() {
        show(on = true)

        composeRule.onNodeWithText("Text formatting").assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
    }

    @Test
    fun theSourcesAreStillThere() {
        show(on = false)

        composeRule.onNodeWithText("Photos").performClick()

        assertEquals(listOf(UiseAttachSource.Photos), picked)
    }
}
