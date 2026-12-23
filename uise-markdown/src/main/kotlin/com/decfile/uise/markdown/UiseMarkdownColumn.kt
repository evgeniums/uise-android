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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import com.decfile.uise.theme.UiseTheme

/**
 * A [document] as a page that scrolls, one item of a lazy list for each block, so that a long one stays quick. It is
 * drawn as [UiseMarkdownText] draws it, and its text can be selected. See there for the callbacks.
 */
@Composable
fun UiseMarkdownColumn(
    document: UiseMarkdownDocument,
    onLinkClick: (url: String) -> Unit,
    modifier: Modifier = Modifier,
    style: UiseMarkdownStyle = UiseMarkdownDefaults.style(),
    onCopyCode: ((code: String) -> Unit)? = null,
    onCopyTable: ((table: UiseMarkdownBlock.Table) -> Unit)? = null,
    onExpand: ((block: UiseMarkdownBlock) -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(UiseTheme.spacing.md),
    state: LazyListState = rememberLazyListState(),
) {
    val scope =
        rememberMarkdownScope(style, onLinkClick, onCopyCode, null, null, onCopyTable, onExpand, null)
    val direction = remember(document) { firstStrongDirection(document.plainText()) }
    CompositionLocalProvider(LocalLayoutDirection provides (direction ?: LocalLayoutDirection.current)) {
        SelectionContainer(modifier) {
            LazyColumn(
                state = state,
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(style.blockSpacing),
            ) {
                items(document.blocks) { block -> Box(Modifier.fillMaxWidth()) { MarkdownBlock(block, scope, 0) } }
            }
        }
    }
}
