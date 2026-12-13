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

package com.decfile.uise.qr

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.decfile.uise.theme.UiseTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xxhdpi")
class UiseQrScannerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()

    private fun hasCamera(has: Boolean) =
        shadowOf(app.packageManager).setSystemFeature(PackageManager.FEATURE_CAMERA_ANY, has)

    /** Answers the image picker with [uri], and the permission request with a refusal. */
    private fun answering(uri: Uri?) =
        object : ActivityResultRegistryOwner {
            var requested: Any? = null
            override val activityResultRegistry =
                object : ActivityResultRegistry() {
                    override fun <I, O> onLaunch(
                        requestCode: Int,
                        contract: ActivityResultContract<I, O>,
                        input: I,
                        options: ActivityOptionsCompat?,
                    ) {
                        requested = input
                        val answer: Any? =
                            if (contract is ActivityResultContracts.PickVisualMedia) uri else false
                        dispatchResult(requestCode, answer)
                    }
                }
        }

    private fun show(
        owner: ActivityResultRegistryOwner = answering(null),
        state: UiseQrScannerState = UiseQrScannerState(active = true, paused = false),
        imagePick: Boolean = true,
        onResult: (UiseQrResult) -> Unit = {},
    ) {
        composeRule.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                UiseTheme { UiseQrScanner(onResult, Modifier.size(360.dp, 600.dp), state, imagePick = imagePick) }
            }
        }
    }

    private fun codeFile(text: String): Uri {
        val bitmap = (uiseQrEncode(text) as UiseQrEncodeResult.Success).matrix.toBitmap()
        val file = File.createTempFile("code", ".png", app.cacheDir)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return Uri.fromFile(file)
    }

    @Test
    fun withoutACameraOnlyImagesAreOffered() {
        hasCamera(false)
        show()
        composeRule.onNodeWithText("This device has no camera.").assertIsDisplayed()
        composeRule.onNodeWithText("Scan an image").assertIsDisplayed()
        composeRule.onNodeWithText("Allow camera").assertDoesNotExist()
    }

    @Test
    fun withoutImagePickNoImageIsOffered() {
        hasCamera(false)
        show(imagePick = false)
        composeRule.onNodeWithText("Scan an image").assertDoesNotExist()
    }

    @Test
    fun aRefusalWithoutRationaleLeadsToTheSettings() {
        hasCamera(true)
        show()
        composeRule.onNodeWithText("Allow camera").performClick()
        composeRule.onNodeWithText("Open settings").performClick()

        val started = shadowOf(app).nextStartedActivity
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, started.action)
        assertEquals("package:${app.packageName}", started.dataString)
        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK, started.flags and Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    @Test
    fun aRefusalWithRationaleAsksAgain() {
        hasCamera(true)
        shadowOf(app.packageManager)
            .setShouldShowRequestPermissionRationale(Manifest.permission.CAMERA, true)
        show()
        composeRule.onNodeWithText("Allow camera").assertIsDisplayed()
        composeRule
            .onNodeWithText("The scanner reads the code with the camera. Without access it cannot scan.")
            .assertIsDisplayed()
    }

    @Test
    fun aPickedImageIsDeliveredOnceAndPauses() {
        hasCamera(false)
        val state = UiseQrScannerState(active = true, paused = false)
        val results = mutableListOf<String>()
        show(answering(codeFile("picked")), state) { results += it.text }

        composeRule.onNodeWithText("Scan an image").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) { results.isNotEmpty() }

        assertEquals(listOf("picked"), results)
        assertEquals(true, state.paused)
    }

    @Test
    fun anImageWithoutACodeIsSaidToHaveNone() {
        hasCamera(false)
        val file = File.createTempFile("empty", ".png", app.cacheDir).apply { writeText("not an image") }
        show(answering(Uri.fromFile(file)))

        composeRule.onNodeWithText("Scan an image").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("No QR code found in this image").fetchSemanticsNodes().size == 1
        }
    }

    @Test
    fun theButtonsOverTheCameraCallBack() {
        val calls = mutableListOf<String>()
        composeRule.setContent {
            UiseTheme {
                UiseQrScannerLayout(
                    state =
                        UiseQrScannerUiState(UiseQrScannerStatus.Scanning, torchOn = false, canSwitchCamera = true),
                    modifier = Modifier.size(360.dp, 600.dp),
                    onToggleTorch = { calls += "torch" },
                    onSwitchCamera = { calls += "switch" },
                    onPickImage = { calls += "image" },
                )
            }
        }
        composeRule.onNodeWithContentDescription("Turn the torch on").performClick()
        composeRule.onNodeWithContentDescription("Switch camera").performClick()
        composeRule.onNodeWithText("Scan an image").performClick()
        assertEquals(listOf("torch", "switch", "image"), calls)
    }
}
