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

import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * [UiseImageCropper] in a window of its own that covers the screen, with light system bar icons on its black
 * ground. The caller stops showing it on [onResult]. Back is a cancel.
 */
@Composable
fun UiseImageCropperDialog(
    content: UiseImageContent,
    outputSize: IntSize,
    onResult: (UiseCropResult) -> Unit,
    shape: UiseCropShape = UiseCropShape.Circle,
    allowUpscale: Boolean = true,
    title: String? = null,
    state: UiseCropState = rememberUiseCropState(),
) {
    Dialog(
        onDismissRequest = { onResult(UiseCropResult.Cancelled) },
        properties =
            DialogProperties(
                // The screen handles Back itself: after a failure to open the picture, Back reports the failure.
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        val view = LocalView.current
        val window = (view.parent as? DialogWindowProvider)?.window
        DisposableEffect(window) {
            if (window != null) {
                window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.BLACK))
                if (Build.VERSION.SDK_INT >= 28) {
                    window.attributes =
                        window.attributes.apply {
                            layoutInDisplayCutoutMode =
                                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                        }
                }
                WindowCompat.setDecorFitsSystemWindows(window, false)
                @Suppress("DEPRECATION") // Needed before Android 15, which draws behind the bars by itself.
                run {
                    window.statusBarColor = android.graphics.Color.TRANSPARENT
                    window.navigationBarColor = android.graphics.Color.TRANSPARENT
                }
                WindowInsetsControllerCompat(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
            onDispose {}
        }
        UiseImageCropper(
            content = content,
            outputSize = outputSize,
            onResult = onResult,
            modifier = Modifier,
            shape = shape,
            allowUpscale = allowUpscale,
            title = title,
            state = state,
        )
    }
}
