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

package com.decfile.uise.markdown

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xxhdpi")
class UiseCodeFindScrollTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val code = (1..1_000).joinToString("\n") { if (it == 300 || it == 900) "needle $it" else "line $it" }

    @Test
    fun theMatchThatIsSteppedToComesIntoView() {
        var current by mutableIntStateOf(0)
        composeRule.setContent { UiseTheme { UiseCodeView(code, matches = uiseFindInCode(code, "needle"), currentMatch = current) } }

        composeRule.onNodeWithText("needle 300", substring = true).assertIsDisplayed()

        current = 1

        composeRule.onNodeWithText("needle 900", substring = true).assertIsDisplayed()
    }
}
