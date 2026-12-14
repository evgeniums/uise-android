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

package com.decfile.uise.emoji

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import com.decfile.uise.theme.UiseTheme

/**
 * [UiseEmojiPanel] in a bottom sheet. It stays open after a pick; to close it then, remove it from the composition
 * in [onPick]. On a short screen, as a phone held sideways, it takes the whole height.
 *
 * @param onDismiss the sheet was swiped away, or a tap outside it or the back button closed it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UiseEmojiPickerSheet(
    state: UiseEmojiPickerState,
    onPick: (UiseEmoji) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    set: UiseEmojiSet = UiseEmojiSet.All,
    catalog: UiseEmojiCatalog? = rememberUiseEmojiCatalog(),
) {
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val fraction =
        if (windowHeight < UiseEmojiPickerDefaults.ShortScreenHeight) {
            1f
        } else {
            UiseEmojiPickerDefaults.SHEET_HEIGHT_FRACTION
        }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = UiseTheme.colors.surfaceContainerLow,
    ) {
        UiseEmojiPanel(
            state = state,
            onPick = onPick,
            modifier = Modifier.fillMaxWidth().fillMaxHeight(fraction),
            set = set,
            catalog = catalog,
        )
    }
}
