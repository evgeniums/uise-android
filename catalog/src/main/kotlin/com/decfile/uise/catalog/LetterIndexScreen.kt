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

package com.decfile.uise.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.decfile.uise.components.UiseAvatar
import com.decfile.uise.components.UiseLetterIndex
import com.decfile.uise.components.UiseListRow
import com.decfile.uise.components.UiseSectionHeader
import kotlinx.coroutines.launch

/** Items of the sample list: a header for each letter, then a few names. */
private val ITEMS: List<Pair<String, String?>> =
    ('A'..'Z').flatMap { letter ->
        listOf(letter.toString() to null) + (1..3).map { letter.toString() to "$letter name $it" }
    }
private val LETTERS = ITEMS.map { it.first }.distinct()

@Composable
internal fun LetterIndexScreen() {
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val current by remember { derivedStateOf { ITEMS[state.firstVisibleItemIndex].first } }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(state = state) {
            items(ITEMS) { (letter, name) ->
                if (name == null) {
                    UiseSectionHeader(letter)
                } else {
                    UiseListRow(title = name, leading = { UiseAvatar(name = name) }, onClick = {})
                }
            }
        }
        UiseLetterIndex(
            letters = LETTERS,
            onSelect = { letter ->
                scope.launch { state.scrollToItem(ITEMS.indexOfFirst { it.first == letter }) }
            },
            selected = current,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}
