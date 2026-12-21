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

import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.decfile.uise.theme.UiseTheme

/**
 * [UiseSendFilesScreen] in a window of its own that covers the screen. The caller stops showing it on
 * [onResult]. Back is a cancel.
 */
@Composable
fun UiseSendFilesDialog(
    state: UiseSendFilesState,
    onResult: (UiseSendFilesResult) -> Unit,
    onAddMore: (() -> Unit)? = null,
    onEditImage: ((UiseAttachItem) -> Unit)? = null,
    commentSuggestions: (@Composable (UiseSendFilesState) -> Unit)? = null,
) {
    Dialog(
        onDismissRequest = { onResult(UiseSendFilesResult.Cancel(state.comment.text)) },
        properties =
            DialogProperties(
                // The screen handles Back itself.
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        val view = LocalView.current
        val window = (view.parent as? DialogWindowProvider)?.window
        val ground = UiseTheme.colors.surface.toArgb()
        val light = UiseTheme.colors.isLight
        SideEffect {
            if (window == null) return@SideEffect
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            window.setBackgroundDrawable(ColorDrawable(ground))
            // The comment field has to stay above the keyboard.
            @Suppress("DEPRECATION") // Still what makes the keyboard an inset before Android 11.
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            if (Build.VERSION.SDK_INT >= 28) {
                window.attributes =
                    window.attributes.apply {
                        layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
            }
            WindowCompat.setDecorFitsSystemWindows(window, false)
            // Without it the system fills the areas of its bars with black.
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            @Suppress("DEPRECATION") // Needed before Android 15, which draws behind the bars by itself.
            run {
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
            }
            WindowInsetsControllerCompat(window, view).apply {
                isAppearanceLightStatusBars = light
                isAppearanceLightNavigationBars = light
            }
        }
        UiseSendFilesScreen(
            state = state,
            onResult = onResult,
            onAddMore = onAddMore,
            onEditImage = onEditImage,
            commentSuggestions = commentSuggestions,
        )
    }
}
