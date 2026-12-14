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

import android.net.Uri
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.input.TextFieldValue
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The rename dialog. No screen size is set here: under Robolectric a text field in a dialog never lets
 * Compose go idle once the screen has a size of its own.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UiseSendFilesRenameTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val report = UiseAttachItem(Uri.parse("content://test/1"), "report.pdf", "application/pdf", 1000)

    private lateinit var state: UiseSendFilesState

    private fun askForAnotherName(name: String) {
        state = UiseSendFilesState(UiseSendLimits(), UiseSendOptions(), TextFieldValue()).apply { add(listOf(report)) }
        composeRule.setContent { UiseTheme { UiseSendFilesScreen(state, onResult = {}) } }
        composeRule.onNodeWithContentDescription("Options of report.pdf").performClick()
        composeRule.onNodeWithText("Rename file").performClick()
        composeRule.onNode(hasSetTextAction() and hasText("report.pdf")).performTextReplacement(name)
    }

    @Test
    fun renamingChangesTheName() {
        askForAnotherName("summary.pdf")

        composeRule.onNodeWithText("Rename").performClick()

        composeRule.onNodeWithText("summary.pdf").assertExists()
        assertEquals(report.key, state.items.single().key)
    }

    @Test
    fun aNameWithASlashCannotBeTaken() {
        askForAnotherName("a/b.pdf")

        composeRule.onNodeWithText("Rename").assertIsNotEnabled()
    }
}
