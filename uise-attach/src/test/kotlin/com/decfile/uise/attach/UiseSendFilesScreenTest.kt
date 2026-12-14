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
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.input.TextFieldValue
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.compose.ui.unit.dp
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
class UiseSendFilesScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val results = mutableListOf<UiseSendFilesResult>()
    private val edited = mutableListOf<UiseAttachItem>()
    private lateinit var state: UiseSendFilesState

    private val report = file("report.pdf", "application/pdf")
    private val notes = file("notes.txt", "text/plain")
    private val photo = file("photo.jpg", "image/jpeg").copy(width = 40, height = 30)
    private val tall = file("tall.png", "image/png").copy(width = 10, height = 200)
    private val heic = file("shot.heic", "image/heic").copy(width = 40, height = 30)

    private fun file(name: String, type: String) =
        UiseAttachItem(Uri.parse("content://test/$name"), name, type, 1000)

    private object NoPictures : UiseThumbnails {
        override fun cached(item: UiseAttachItem, maxSide: Int): ImageBitmap? = null

        override suspend fun load(item: UiseAttachItem, maxSide: Int): ImageBitmap? = null
    }

    private fun show(
        vararg items: UiseAttachItem,
        limits: UiseSendLimits = UiseSendLimits(),
        editor: Boolean = false,
        addMore: (() -> Unit)? = null,
    ) {
        state = UiseSendFilesState(limits, UiseSendOptions(), TextFieldValue()).apply { add(items.toList()) }
        composeRule.setContent {
            CompositionLocalProvider(LocalUiseThumbnails provides NoPictures) {
                UiseTheme {
                    UiseSendFilesScreen(
                        state = state,
                        onResult = { results += it },
                        onAddMore = addMore,
                        onEditImage = if (editor) ({ edited += it }) else null,
                    )
                }
            }
        }
    }

    private fun text(text: String) = composeRule.onNodeWithText(text)

    private fun described(description: String) = composeRule.onNodeWithContentDescription(description)

    private fun menuOf(name: String) = described("Options of $name").performClick()

    private fun type(comment: String) = described("Add a comment…").performTextInput(comment)

    /** A row writes its name; a tile only speaks it. */
    private fun assertRow(name: String) = text(name).assertExists()

    private fun assertTile(name: String) {
        described(name).assertExists()
        text(name).assertDoesNotExist()
    }

    @Test
    fun removingAnItemUpdatesTheTitle() {
        show(report, notes)
        text("2 files selected").assertExists()

        menuOf("notes.txt")
        text("Remove").performClick()

        text("notes.txt").assertDoesNotExist()
        text("Send as a file").assertExists()
        assertEquals(emptyList<UiseSendFilesResult>(), results)
    }

    @Test
    fun removingTheLastItemCancelsWithTheComment() {
        show(report)
        type("see this")

        menuOf("report.pdf")
        text("Remove").performClick()

        assertEquals(listOf(UiseSendFilesResult.Cancel("see this")), results)
    }

    @Test
    fun anAdditionOverTheLimitSaysWhatWasRefused() {
        show(report, notes, limits = UiseSendLimits(maxItems = 3))

        composeRule.runOnIdle { state.add(listOf(photo, tall)) }

        text("At most 3 files can be sent at once. None of the 2 files were added.").assertExists()
        text("2 files selected").assertExists()
    }

    @Test
    fun addingIsOfferedWhileThereIsRoom() {
        var asked = 0
        show(report, limits = UiseSendLimits(maxItems = 2), addMore = { asked++ })

        described("Add files").assertIsEnabled().performClick()
        composeRule.runOnIdle { state.add(listOf(notes)) }

        described("Add files").assertIsNotEnabled()
        assertEquals(1, asked)
    }

    @Test
    fun withoutAWayToAddThereIsNoButton() {
        show(report)

        described("Add files").assertDoesNotExist()
    }

    @Test
    fun oneFileHasNoOptions() {
        show(report)

        listOf("Full quality", "Send as documents", "Group items", "Remember this choice").forEach {
            text(it).assertDoesNotExist()
        }
    }

    @Test
    fun onePhotoHasNothingToGroup() {
        show(photo)

        listOf("Full quality", "Send as documents", "Remember this choice").forEach { text(it).assertExists() }
        text("Group items").assertDoesNotExist()
    }

    @Test
    fun whatIsSentCarriesTheChoicesAndTheComment() {
        show(photo, report)
        type("hello")

        text("Full quality").performClick()
        text("Group items").performClick()
        text("Remember this choice").performClick()
        described("Send").performClick()

        val options = UiseSendOptions(fullQuality = true, groupItems = false, rememberChoice = true)
        assertEquals(listOf(UiseSendFilesResult.Send(listOf(photo, report), options, "hello")), results)
    }

    @Test
    fun sendingAsDocumentsTurnsPhotosIntoRows() {
        show(photo)
        assertTile("photo.jpg")
        text("Send an image").assertExists()

        text("Send as documents").performClick()

        assertRow("photo.jpg")
        text("Send as a file").assertExists()
        text("Send as documents").assertExists()
    }

    @Test
    fun aTooTallImageAndAListedTypeAreRows() {
        show(photo, tall, heic)

        assertTile("photo.jpg")
        assertRow("tall.png")
        assertRow("shot.heic")
        text("3 files selected").assertExists()
    }

    @Test
    fun theCrossGivesTheCommentBack() {
        show(report)
        type("later")

        described("Cancel").performClick()

        assertEquals(listOf(UiseSendFilesResult.Cancel("later")), results)
    }

    @Test
    fun backGivesTheCommentBack() {
        show(report)
        type("later")

        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        assertEquals(listOf(UiseSendFilesResult.Cancel("later")), results)
    }

    @Test
    fun theCommentStopsAtItsLimit() {
        show(report, limits = UiseSendLimits(maxCommentLength = 5))

        type("abcdefgh")

        assertEquals("abcde", state.comment.text)
    }

    @Test
    fun withoutAnEditorAPhotoCannotBeEdited() {
        show(photo)

        menuOf("photo.jpg")

        text("Remove").assertExists()
        text("Edit image").assertDoesNotExist()
    }

    @Test
    fun anEditorIsHandedThePhoto() {
        show(photo, editor = true)

        menuOf("photo.jpg")
        text("Edit image").performClick()

        assertEquals(listOf(photo), edited)
    }

    @Test
    fun aTooTallImageShownAsAFileCanBeEdited() {
        show(tall, editor = true)

        menuOf("tall.png")
        text("Edit image").performClick()

        assertEquals(listOf(tall), edited)
    }

    @Test
    fun aPhotoSentAsADocumentCanBeEdited() {
        show(photo, editor = true)
        text("Send as documents").performClick()

        menuOf("photo.jpg")
        text("Edit image").performClick()

        assertEquals(listOf(photo), edited)
    }

    @Test
    fun anImageOfAListedTypeCannotBeEdited() {
        show(heic, editor = true)

        menuOf("shot.heic")

        text("Edit image").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w800dp-h360dp-land-xxhdpi")
    fun onAShortScreenAPhotoLeavesRoomForTheRest() {
        show(photo, report)

        // Half of what 360 dp leaves beside the title (64) and the comment bar (56).
        described("photo.jpg").assertHeightIsEqualTo(120.dp)
        assertRow("report.pdf")
    }

    @Test
    fun aFileRowHasNothingToEdit() {
        show(report, editor = true)

        menuOf("report.pdf")

        text("Edit image").assertDoesNotExist()
    }
}
