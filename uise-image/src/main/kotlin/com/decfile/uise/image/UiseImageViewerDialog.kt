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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * [UiseImageViewer] in a window of its own that covers the screen and hides the system bars; a swipe from an
 * edge shows them for a moment. They come back when the window closes. [onDismissRequest] is called when the
 * viewer has closed; the caller then stops showing the dialog.
 */
@Composable
fun UiseImageViewerDialog(
    items: List<UiseViewerItem>,
    loader: UiseImageLoader,
    onDismissRequest: () -> Unit,
    state: UiseImageViewerState = rememberUiseImageViewerState(items.firstOrNull()?.key),
    hasMoreBefore: Boolean = false,
    hasMoreAfter: Boolean = false,
    onLoadMore: (UiseViewerDirection) -> Unit = {},
    firstPosition: Long = 0,
    totalCount: Long? = null,
    actions: (UiseViewerItem) -> List<UiseViewerAction> = { emptyList() },
    stripScope: UiseViewerStripScope = UiseViewerStripScope.Album,
    upscaleSmallImages: Boolean = true,
    originBounds: (Any) -> Rect? = { null },
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties =
            DialogProperties(
                // The viewer handles Back itself, so that it can close with its animation.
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
                window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                window.setDimAmount(0f)
                // The viewer animates its own opening and closing.
                window.setWindowAnimations(0)
                if (Build.VERSION.SDK_INT >= 28) {
                    window.attributes =
                        window.attributes.apply {
                            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                        }
                }
                WindowCompat.setDecorFitsSystemWindows(window, false)
                WindowInsetsControllerCompat(window, view).systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
            onDispose {}
        }
        // The viewer says when: hiding the bars moves the screen behind, which must not show.
        val systemBars: (Boolean) -> Unit =
            remember(window, view) {
                { hidden ->
                    if (window != null) {
                        val controller = WindowInsetsControllerCompat(window, view)
                        if (hidden) {
                            controller.hide(WindowInsetsCompat.Type.systemBars())
                        } else {
                            controller.show(WindowInsetsCompat.Type.systemBars())
                        }
                    }
                }
            }
        CompositionLocalProvider(LocalUiseViewerSystemBars provides systemBars) {
            UiseImageViewer(
                items = items,
                loader = loader,
                onDismiss = onDismissRequest,
                modifier = Modifier,
                state = state,
                hasMoreBefore = hasMoreBefore,
                hasMoreAfter = hasMoreAfter,
                onLoadMore = onLoadMore,
                firstPosition = firstPosition,
                totalCount = totalCount,
                actions = actions,
                stripScope = stripScope,
                upscaleSmallImages = upscaleSmallImages,
                originBounds = originBounds,
            )
        }
    }
}
