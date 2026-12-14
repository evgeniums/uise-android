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

import android.Manifest
import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val Authority = "com.decfile.uise.attach.flow"

/** The flow with the system's pickers and camera answered by the test. No screen-size qualifiers: see the rename test. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UiseAttachFlowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val shots = File(app.cacheDir, "shots")
    private val results = mutableListOf<UiseSendFilesResult>()
    private lateinit var controller: UiseAttachController

    private class Launch(val contract: ActivityResultContract<*, *>, val input: Any?, val code: Int)

    private val launches = mutableListOf<Launch>()
    private val pickers =
        object : ActivityResultRegistryOwner {
            override val activityResultRegistry =
                object : ActivityResultRegistry() {
                    override fun <I, O> onLaunch(
                        requestCode: Int,
                        contract: ActivityResultContract<I, O>,
                        input: I,
                        options: ActivityOptionsCompat?,
                    ) {
                        launches += Launch(contract, input, requestCode)
                    }
                }
        }

    @Before
    fun setUp() {
        StubProvider.entries.clear()
        Robolectric.buildContentProvider(StubProvider::class.java).create(Authority)
        shadowOf(MimeTypeMap.getSingleton()).addExtensionMimeTypeMapping("jpg", "image/jpeg")
    }

    private val target = UiseCameraTarget("unused", { shots }, { _, file -> Uri.fromFile(file) })

    @Composable
    private fun Flow(limits: UiseSendLimits, camera: UiseCameraTarget?) {
        CompositionLocalProvider(LocalActivityResultRegistryOwner provides pickers) {
            UiseTheme {
                controller = rememberUiseAttachController(limits = limits, camera = camera)
                UiseAttachFlow(controller, onResult = { results += it })
            }
        }
    }

    private fun show(limits: UiseSendLimits = UiseSendLimits(), camera: UiseCameraTarget? = target) =
        composeRule.setContent { Flow(limits, camera) }

    private fun <O> answer(result: O) {
        composeRule.runOnIdle { pickers.activityResultRegistry.dispatchResult(launches.last().code, result) }
        composeRule.waitForIdle()
    }

    private fun run(block: () -> Unit) {
        composeRule.runOnIdle(block)
        composeRule.waitForIdle()
    }

    private fun text(text: String) = composeRule.onNodeWithText(text)

    private fun click(text: String) {
        text(text).performClick()
        composeRule.waitForIdle()
    }

    private fun clickDescribed(description: String) {
        composeRule.onNodeWithContentDescription(description).performClick()
        composeRule.waitForIdle()
    }

    /** Waits for the reading of what was picked, which is off the main thread. */
    private fun await(text: String) =
        composeRule.waitUntil(5_000) { composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun file(name: String): Uri =
        Uri.fromFile(File(app.cacheDir, name).apply { writeText(name) })

    private fun provided(name: String): Uri {
        val content = File(app.cacheDir, name).apply { writeText(name) }
        StubProvider.entries[name] = StubProvider.Entry(content, name, "text/plain", null)
        return Uri.Builder().scheme("content").authority(Authority).appendPath(name).build()
    }

    private fun held(): List<Uri> = app.contentResolver.persistedUriPermissions.map { it.uri }

    private fun pickDocuments(vararg uris: Uri) {
        click("File")
        answer(uris.toList())
    }

    private fun declareCamera() {
        shadowOf(app.packageManager).getInternalMutablePackageInfo(app.packageName).requestedPermissions =
            arrayOf(Manifest.permission.CAMERA)
    }

    /** Writes a picture into the file the camera was told to write, and says it did. */
    private fun shoot(): File {
        val uri = launches.last().input as Uri
        val file = File(uri.path!!)
        file.outputStream().use {
            Bitmap.createBitmap(40, 30, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it)
        }
        answer(true)
        await("Send an image")
        return file
    }

    @Test
    fun thePhotoPickerIsAskedForAsManyAsStillFit() {
        show(limits = UiseSendLimits(maxItems = 3))
        run { controller.openSheet() }

        click("Photos")
        assertTrue(launches.last().contract is UisePickVisuals)
        assertEquals(3, launches.last().input)

        answer(listOf(file("a.txt"), file("b.txt")))
        await("2 files selected")
        clickDescribed("Add files")
        click("Photos")

        assertEquals(1, launches.last().input)
    }

    @Test
    fun whatIsPickedOpensTheScreenAndClosesTheSheet() {
        show()
        run { controller.openSheet() }

        pickDocuments(file("a.txt"))
        await("Send as a file")

        text("a.txt").assertExists()
        text("Photos").assertDoesNotExist()
    }

    @Test
    fun aPickerLeftWithoutAPickLeavesTheSheet() {
        show()
        run { controller.openSheet() }

        pickDocuments()

        text("Photos").assertExists()
        assertEquals(emptyList<UiseSendFilesResult>(), results)
    }

    @Test
    fun closingTheSheetGivesTheCommentBack() {
        show()
        run { controller.openSheet("a draft") }

        composeRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss))
            .onFirst()
            .performSemanticsAction(SemanticsActions.Dismiss)
        composeRule.waitForIdle()

        assertEquals(listOf(UiseSendFilesResult.Cancel("a draft")), results)
        text("Photos").assertDoesNotExist()
    }

    @Test
    fun aPickOverTheLimitIsSaidInTheSheet() {
        show(limits = UiseSendLimits(maxItems = 1))
        run { controller.openSheet() }

        pickDocuments(provided("a.txt"), provided("b.txt"))
        await("At most 1 file can be sent at once. None of the 2 files were added.")

        text("Photos").assertExists()
        text("a.txt").assertDoesNotExist()
        assertEquals(emptyList<Uri>(), held())
    }

    @Test
    fun whatCannotBeReadIsSaid() {
        show()
        run { controller.openSheet() }
        val missing = Uri.fromFile(File(app.cacheDir, "missing.txt"))

        pickDocuments(file("a.txt"), missing)

        await("1 file could not be read.")
        text("a.txt").assertExists()
    }

    @Test
    fun nothingReadableIsSaidInTheSheet() {
        show()
        run { controller.openSheet() }

        pickDocuments(Uri.fromFile(File(app.cacheDir, "missing.txt")))

        await("That could not be opened.")
        text("Photos").assertExists()
    }

    @Test
    fun itemsFromOutsideAreAddedToThoseListed() {
        show()
        run { controller.open(listOf(UiseAttachItem(file("a.txt"), "a.txt", "text/plain", 1)), "typed") }
        text("Send as a file").assertExists()
        text("typed").assertExists()

        run { controller.open(listOf(UiseAttachItem(file("b.txt"), "b.txt", "text/plain", 1))) }

        text("2 files selected").assertExists()
    }

    @Test
    fun readAccessIsKeptUntilTheSendIsCancelled() {
        show()
        run { controller.openSheet() }
        val uri = provided("a.txt")
        pickDocuments(uri)
        await("Send as a file")
        assertEquals(listOf(uri), held())

        clickDescribed("Cancel")

        assertEquals(emptyList<Uri>(), held())
    }

    @Test
    fun removingAnItemGivesUpItsReadAccess() {
        show()
        run { controller.openSheet() }
        val first = provided("a.txt")
        val second = provided("b.txt")
        pickDocuments(first, second)
        await("2 files selected")

        clickDescribed("Options of a.txt")
        click("Remove")

        assertEquals(listOf(second), held())
    }

    @Test
    fun whatIsSentStaysReadable() {
        show()
        run { controller.openSheet() }
        val uri = provided("a.txt")
        pickDocuments(uri)
        await("Send as a file")

        clickDescribed("Send")

        assertTrue(results.single() is UiseSendFilesResult.Send)
        assertEquals(listOf(uri), held())
        run { uiseReleaseAttachAccess(app, (results.single() as UiseSendFilesResult.Send).items) }
        assertEquals(emptyList<Uri>(), held())
    }

    @Test
    fun withoutACameraTargetThereIsNoCamera() {
        show(camera = null)
        run { controller.openSheet() }

        text("Camera").assertDoesNotExist()
    }

    @Test
    fun anAppThatDoesNotDeclareTheCameraStartsItAtOnce() {
        show()
        run { controller.openSheet() }

        click("Camera")

        assertTrue(launches.single().contract is ActivityResultContracts.TakePicture)
    }

    @Test
    fun anAppThatDeclaresTheCameraAsksForItFirst() {
        declareCamera()
        show()
        run { controller.openSheet() }

        click("Camera")
        assertTrue(launches.single().contract is ActivityResultContracts.RequestPermission)
        assertEquals(Manifest.permission.CAMERA, launches.single().input)
        answer(true)

        assertTrue(launches.last().contract is ActivityResultContracts.TakePicture)
    }

    @Test
    fun aRefusedCameraPermissionIsSaid() {
        declareCamera()
        shadowOf(app.packageManager).setShouldShowRequestPermissionRationale(Manifest.permission.CAMERA, true)
        show()
        run { controller.openSheet() }

        click("Camera")
        answer(false)

        text("Camera access was not allowed.").assertExists()
        text("Open settings").assertDoesNotExist()
        assertEquals(1, launches.size)
    }

    @Test
    fun aPermanentlyRefusedCameraLeadsToTheSettings() {
        declareCamera()
        show()
        run { controller.openSheet() }

        click("Camera")
        answer(false)

        text("Camera access is off. Allow it in the app settings.").assertExists()
        text("Open settings").assertExists()
    }

    @Test
    fun aShotIsListedAndDeletedWhenTheSendIsCancelled() {
        show()
        run { controller.openSheet() }
        click("Camera")
        val file = shoot()
        assertTrue(file.name.matches(Regex("IMG_\\d{8}_\\d{6}\\.jpg")))
        text(file.name).assertDoesNotExist() // A photo is shown as a picture.
        composeRule.onNodeWithContentDescription(file.name).assertExists()

        clickDescribed("Cancel")

        assertFalse(file.exists())
    }

    @Test
    fun aShotThatIsSentStays() {
        show()
        run { controller.openSheet() }
        click("Camera")
        val file = shoot()

        clickDescribed("Send")

        assertTrue(file.exists())
    }

    @Test
    fun aCameraLeftWithoutAShotLeavesNoFile() {
        show()
        run { controller.openSheet() }
        click("Camera")
        val file = File((launches.last().input as Uri).path!!)
        file.writeText("half")

        answer(false)

        assertFalse(file.exists())
        text("Photos").assertExists()
    }

    @Test
    fun anEditedShotReplacesTheFileTheCameraWrote() {
        show()
        run { controller.openSheet() }
        click("Camera")
        val file = shoot()
        val item = controller.session!!.items.single()
        val edited = file("edited.jpg")

        run { controller.replaceImage(item.key, item.copy(uri = edited)) }

        assertFalse(file.exists())
        assertEquals(edited, controller.session!!.items.single().uri)
        clickDescribed("Cancel")
        assertTrue(File(edited.path!!).exists())
    }

    @Test
    fun theSheetAndTheAnswerOfAPickerSurviveRecreation() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { Flow(UiseSendLimits(), target) }
        run { controller.openSheet("a draft") }
        click("File")

        restoration.emulateSavedInstanceStateRestore()
        answer(listOf(file("a.txt")))
        await("Send as a file")

        text("a draft").assertExists()
    }

    @Test
    fun theScreenSurvivesRecreation() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { Flow(UiseSendLimits(), target) }
        run { controller.openSheet() }
        pickDocuments(provided("a.txt"), provided("b.txt"))
        await("2 files selected")
        composeRule.onNodeWithContentDescription("Add a comment…").performTextInput("kept")

        restoration.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        text("2 files selected").assertExists()
        text("kept").assertExists()
        clickDescribed("Options of a.txt")
        click("Remove")
        assertEquals(1, held().size)
    }

    @Test
    fun aShotTakenAcrossRecreationIsStillAShot() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { Flow(UiseSendLimits(), target) }
        run { controller.openSheet() }
        click("Camera")

        restoration.emulateSavedInstanceStateRestore()
        val file = shoot()
        clickDescribed("Cancel")

        assertFalse(file.exists())
    }
}
