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

package com.decfile.uise.image

import android.view.View
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import com.decfile.uise.theme.UiseTheme
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UiseImageViewerDialogDeviceTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun statusBarsVisible(view: View): Boolean? {
        var visible: Boolean? = null
        compose.runOnUiThread {
            visible = ViewCompat.getRootWindowInsets(view)?.isVisible(WindowInsetsCompat.Type.statusBars())
        }
        return visible
    }

    /** The root view of the dialog: the window that is not the activity's. */
    private fun dialogView(): View? {
        var found: View? = null
        compose.runOnUiThread {
            val activityRoot = compose.activity.window.decorView
            found = WindowInspector.getGlobalWindowViews().lastOrNull { it !== activityRoot && it.isAttachedToWindow }
        }
        return found
    }

    @Test
    @SdkSuppress(minSdkVersion = 30)
    fun theDialogHidesTheSystemBarsAndTheyComeBack() {
        var show by mutableStateOf(false)
        compose.setContent {
            UiseTheme {
                if (show) {
                    UiseImageViewerDialog(
                        items = listOf(UiseViewerItem(0, 400, 300, title = "Item")),
                        loader = { _, _ -> flowOf(UiseImageLoad.Failed()) },
                        onDismissRequest = { show = false },
                    )
                }
            }
        }
        val activityRoot = compose.activity.window.decorView
        compose.waitUntil(5_000) { statusBarsVisible(activityRoot) == true }

        show = true
        compose.waitUntil(5_000) { dialogView()?.let { statusBarsVisible(it) } == false }

        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitUntil(5_000) { !show }
        compose.waitUntil(5_000) { statusBarsVisible(activityRoot) == true }
    }
}
