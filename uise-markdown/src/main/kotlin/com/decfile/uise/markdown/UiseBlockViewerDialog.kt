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

import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.decfile.uise.R
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.theme.UiseTheme
import com.decfile.uise.markdown.R as MarkdownR

/**
 * A table or a block of code in a window of its own that covers the screen, for `onExpand` of [UiseMarkdownText]: a bar
 * with its title and the buttons, and [UiseTableView] or [UiseCodeView] under it. Other blocks are not shown. Back and
 * the close button call [onDismissRequest]; the caller then stops showing the dialog.
 *
 * @param style that of the text the block comes from, if its content colour reads on the surface colour of the theme.
 * @param onCopyCode called by the copy button of code; `null` copies to the clipboard.
 * @param onCopyTable called by the copy button of a table; `null` copies it as text with tabs and as HTML.
 * @param onCodeClick called by a tap on inline code in a table, with its text; `null`: inline code takes no taps.
 */
@Composable
fun UiseBlockViewerDialog(
    block: UiseMarkdownBlock,
    onDismissRequest: () -> Unit,
    onLinkClick: (url: String) -> Unit,
    style: UiseMarkdownStyle = UiseMarkdownDefaults.style(UiseTheme.colors.onSurface),
    onCopyCode: ((code: String) -> Unit)? = null,
    onCopyTable: ((table: UiseMarkdownBlock.Table) -> Unit)? = null,
    onCodeClick: ((code: String) -> Unit)? = null,
) {
    if (block !is UiseMarkdownBlock.Code && block !is UiseMarkdownBlock.Table) return
    // Kept here, outside the window of the dialog, with the state of the screen that shows it.
    var wrap by rememberSaveable { mutableStateOf(false) }
    Dialog(
        onDismissRequest = onDismissRequest,
        properties =
            DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        FullScreenWindow()
        UiseBlockViewer(block, onDismissRequest, onLinkClick, style, wrap, { wrap = it }, onCopyCode, onCopyTable, onCodeClick)
    }
}

/** Makes the window of a dialog cover the screen, also behind the system bars, whose icons read on the surface colour. */
@Composable
private fun FullScreenWindow() {
    val view = LocalView.current
    val window = (view.parent as? DialogWindowProvider)?.window
    val ground = UiseTheme.colors.surface.toArgb()
    val light = UiseTheme.colors.isLight
    SideEffect {
        if (window == null) return@SideEffect
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        window.setBackgroundDrawable(ColorDrawable(ground))
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes =
                window.attributes.apply {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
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
}

/** What [UiseBlockViewerDialog] shows in its window. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun UiseBlockViewer(
    block: UiseMarkdownBlock,
    onClose: () -> Unit,
    onLinkClick: (url: String) -> Unit,
    style: UiseMarkdownStyle,
    wrap: Boolean,
    onWrapChange: (Boolean) -> Unit,
    onCopyCode: ((code: String) -> Unit)? = null,
    onCopyTable: ((table: UiseMarkdownBlock.Table) -> Unit)? = null,
    onCodeClick: ((code: String) -> Unit)? = null,
) {
    val copyCode = onCopyCode ?: rememberClipboardCopy()
    val copyTable = onCopyTable ?: rememberClipboardCopyTable()
    Surface(Modifier.fillMaxSize(), color = UiseTheme.colors.surface, contentColor = UiseTheme.colors.onSurface) {
        Column {
            TopAppBar(
                title = {
                    val title =
                        if (block is UiseMarkdownBlock.Code) {
                            block.language?.takeIf { it.isNotBlank() } ?: stringResource(MarkdownR.string.uise_md_viewer_code)
                        } else {
                            stringResource(MarkdownR.string.uise_md_viewer_table)
                        }
                    Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    IconButton(onClose) { UiseIcon(R.drawable.uise_ic_x, stringResource(MarkdownR.string.uise_md_viewer_close)) }
                },
                actions = {
                    if (block is UiseMarkdownBlock.Code) {
                        IconToggleButton(wrap, onWrapChange) {
                            UiseIcon(R.drawable.uise_ic_text_wrap, stringResource(MarkdownR.string.uise_md_viewer_wrap))
                        }
                    }
                    val copyLabel =
                        if (block is UiseMarkdownBlock.Code) MarkdownR.string.uise_md_copy_code else MarkdownR.string.uise_md_copy_table
                    IconButton({
                        when (block) {
                            is UiseMarkdownBlock.Code -> copyCode(block.code)
                            is UiseMarkdownBlock.Table -> copyTable(block)
                            else -> Unit
                        }
                    }) { UiseIcon(R.drawable.uise_ic_copy, stringResource(copyLabel)) }
                },
                windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = UiseTheme.colors.surface),
            )
            val gap = UiseTheme.spacing.md
            val padding: PaddingValues =
                WindowInsets.safeDrawing
                    .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                    .add(WindowInsets(left = gap, right = gap, bottom = gap))
                    .asPaddingValues()
            val fill = Modifier.weight(1f)
            when (block) {
                is UiseMarkdownBlock.Code -> UiseCodeView(block.code, fill, block.language, wrap, style, padding)
                is UiseMarkdownBlock.Table -> UiseTableView(block, onLinkClick, fill, style, onCodeClick, padding)
                else -> Unit
            }
        }
    }
}
