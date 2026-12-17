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

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.decfile.uise.components.UiseIcon
import com.decfile.uise.components.UiseSearchField
import com.decfile.uise.theme.UiseTheme
import kotlinx.coroutines.launch

/** Defaults and test tags of the emoji picker. */
object UiseEmojiPickerDefaults {
    /** The smallest width of a cell of the grid, and its height. */
    val CellSize = 48.dp
    val EmojiSize = 30.dp
    val ToneCellSize = 48.dp
    val ReactionCellSize = 44.dp

    /** How much of the height of the screen the sheet takes. */
    const val SHEET_HEIGHT_FRACTION = 0.6f

    /** Below this height of the window the sheet takes all of it. */
    val ShortScreenHeight = 480.dp

    const val GridTag = "uiseEmojiGrid"
    const val TonesTag = "uiseEmojiTones"

    /** The tag of the cell of an emoji in a section: `recent`, `search` or the name of a category. */
    fun cellTag(section: String, base: String) = "uiseEmoji/$section/$base"
}

private const val SEARCH_SECTION = "search"

private class Section(
    val id: UiseEmojiSection,
    val emoji: List<UiseEmoji>,
) {
    val tag = id.category?.name ?: "recent"
}

/**
 * The emoji picker: a search field, a tab for each category and the grid of emoji. A tap calls [onPick] and the
 * panel stays as it is; whoever shows it closes it when one emoji is all that is wanted. It takes the height it is
 * given.
 *
 * The row of recently used emoji holds the recent ones and then the basic reactions. It keeps still when an emoji of
 * the row is picked, so that a second tap on the same place picks the same emoji.
 *
 * @param state the recently used emoji and the chosen skin tones; [onPick] does not have to update it.
 * @param set which emoji are offered.
 * @param catalog null while it is being read.
 * @param onSearchFocus true while the search field has the focus, and so the keyboard is up for it: a panel that stands where the keyboard
 *   would be makes room for both.
 */
@Composable
fun UiseEmojiPanel(
    state: UiseEmojiPickerState,
    onPick: (UiseEmoji) -> Unit,
    modifier: Modifier = Modifier,
    set: UiseEmojiSet = UiseEmojiSet.All,
    catalog: UiseEmojiCatalog? = rememberUiseEmojiCatalog(),
    onSearchFocus: (Boolean) -> Unit = {},
) {
    UiseEmojiPanelContent(state, onPick, modifier, set, catalog, initialQuery = "", onSearchFocus = onSearchFocus)
}

/** [UiseEmojiPanel] that can start with a search, for previews. */
@Composable
internal fun UiseEmojiPanelContent(
    state: UiseEmojiPickerState,
    onPick: (UiseEmoji) -> Unit,
    modifier: Modifier,
    set: UiseEmojiSet,
    catalog: UiseEmojiCatalog?,
    initialQuery: String,
    onSearchFocus: (Boolean) -> Unit = {},
) {
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    val spacing = UiseTheme.spacing
    // The keyboard of the search field closes when the field loses the focus.
    val focus = LocalFocusManager.current
    val closeKeyboardOnScroll =
        remember(focus) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (source == NestedScrollSource.UserInput) focus.clearFocus()
                    return Offset.Zero
                }
            }
        }
    // A tap that no emoji, tab or button takes: on a header, a gap or an empty result.
    Column(modifier = modifier.onFocusChanged { onSearchFocus(it.hasFocus) }.pointerInput(focus) { detectTapGestures { focus.clearFocus() } }) {
        UiseSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(R.string.uise_emoji_search),
            modifier = Modifier.padding(horizontal = spacing.md),
            onSearch = { focus.clearFocus() },
            onClear = { focus.clearFocus() },
        )
        BoxWithConstraints(
            // Around the tabs and the grid only: a drag inside the search field moves its cursor.
            modifier = Modifier.weight(1f).fillMaxWidth().padding(top = spacing.xs).nestedScroll(closeKeyboardOnScroll),
        ) {
            val columns = ((maxWidth - spacing.md * 2) / UiseEmojiPickerDefaults.CellSize).toInt().coerceAtLeast(1)
            if (catalog == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                return@BoxWithConstraints
            }

            // The recent emoji as the row shows them: see the rule about keeping still above.
            var shownRecent by remember(state) { mutableStateOf(state.recent) }
            val row =
                uiseLeading(
                    recent = shownRecent.mapNotNull { catalog.find(it, set) },
                    basics = catalog.defaultReactions.mapNotNull { catalog.find(it.base, set) },
                    max = columns,
                )
            val pick = { emoji: UiseEmoji ->
                val inRow = row.any { it.base == emoji.base }
                state.pick(emoji)
                if (!inRow) shownRecent = state.recent
                onPick(emoji)
            }

            if (query.isBlank()) {
                Browse(state, catalog, set, row, columns, uiseTabWidth(maxWidth - spacing.md), pick)
            } else {
                Results(state, remember(catalog, set, query) { catalog.search(query, set) }, query, columns, pick)
            }
        }
    }
}

@Composable
private fun Browse(
    state: UiseEmojiPickerState,
    catalog: UiseEmojiCatalog,
    set: UiseEmojiSet,
    recent: List<UiseEmoji>,
    columns: Int,
    tabWidth: Dp,
    onPick: (UiseEmoji) -> Unit,
) {
    val categories = remember(catalog, set) { catalog.categories(set).associateBy { it.id } }
    val sections =
        remember(categories, recent) {
            UiseEmojiSection.entries.mapNotNull { id ->
                val emoji = if (id.category == null) recent else categories[id.category]?.emoji
                emoji?.takeIf { it.isNotEmpty() }?.let { Section(id, it) }
            }
        }
    // The place of the header of each section among the items of the grid.
    val starts = remember(sections) { sections.runningFold(0) { at, section -> at + 1 + section.emoji.size } }
    val gridState = rememberLazyGridState()
    val selected by
        remember(sections, gridState) {
            derivedStateOf {
                val first = gridState.firstVisibleItemIndex
                // The last section may be too short to ever reach the top.
                if (first > 0 && !gridState.canScrollForward) {
                    sections.lastIndex
                } else {
                    (starts.indexOfFirst { it > first } - 1).coerceIn(0, sections.lastIndex.coerceAtLeast(0))
                }
            }
        }
    val scope = rememberCoroutineScope()
    Column {
        Tabs(sections.map { it.id }, selected, tabWidth) { index ->
            // A jump, not an animation: that would draw every emoji on the way, hundreds of them.
            scope.launch { gridState.scrollToItem(starts[index]) }
        }
        Grid(columns, gridState, Modifier.weight(1f)) {
            sections.forEach { section ->
                item(key = section.tag, span = { GridItemSpan(maxLineSpan) }, contentType = "header") {
                    Header(stringResource(section.id.title))
                }
                items(section.emoji, key = { "${section.tag}/${it.base}" }, contentType = { "emoji" }) { emoji ->
                    UiseEmojiCell(
                        emoji = state.preferred(emoji),
                        onPick = onPick,
                        tag = UiseEmojiPickerDefaults.cellTag(section.tag, emoji.base),
                    )
                }
            }
        }
    }
}

@Composable
private fun Results(
    state: UiseEmojiPickerState,
    results: List<UiseEmoji>,
    query: String,
    columns: Int,
    onPick: (UiseEmoji) -> Unit,
) {
    if (results.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Text(
                text = stringResource(R.string.uise_emoji_none),
                style = UiseTheme.typography.material.bodyLarge,
                color = UiseTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(UiseTheme.spacing.xl),
            )
        }
        return
    }
    val gridState = rememberLazyGridState()
    LaunchedEffect(query) { gridState.scrollToItem(0) }
    Grid(columns, gridState, Modifier.fillMaxSize()) {
        items(results, key = { it.base }) { emoji ->
            UiseEmojiCell(
                emoji = state.preferred(emoji),
                onPick = onPick,
                tag = UiseEmojiPickerDefaults.cellTag(SEARCH_SECTION, emoji.base),
            )
        }
    }
}

@Composable
private fun Grid(
    columns: Int,
    state: LazyGridState,
    modifier: Modifier,
    content: LazyGridScope.() -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = state,
        modifier = modifier.fillMaxWidth().testTag(UiseEmojiPickerDefaults.GridTag),
        contentPadding = PaddingValues(horizontal = UiseTheme.spacing.md, vertical = UiseTheme.spacing.xs),
        content = content,
    )
}

@Composable
private fun Header(title: String) {
    Text(
        text = title,
        style = UiseTheme.typography.material.titleSmall,
        color = UiseTheme.colors.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier =
            Modifier
                .padding(horizontal = UiseTheme.spacing.xs, vertical = UiseTheme.spacing.sm)
                .semantics { heading() },
    )
}

/**
 * The width of a tab in a row [available] wide, counted from the start of the first one. The full width of a cell
 * when every section has room; else a width that leaves half a tab at the end of the row, so that one sees there
 * are more.
 */
internal fun uiseTabWidth(available: Dp): Dp {
    val cell = UiseEmojiPickerDefaults.CellSize
    val fitting = (available / cell).toInt()
    return if (fitting >= UiseEmojiSection.entries.size) cell else available / (fitting + 0.5f)
}

/** The tabs of the sections. They scroll when they are wider than the panel, and the selected one is in view. */
@Composable
private fun Tabs(sections: List<UiseEmojiSection>, selected: Int, tabWidth: Dp, onSelect: (Int) -> Unit) {
    val colors = UiseTheme.colors
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = UiseTheme.spacing.md)
                .selectableGroup(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        sections.forEachIndexed { index, section ->
            val chosen = index == selected
            val title = stringResource(section.title)
            val requester = remember { BringIntoViewRequester() }
            LaunchedEffect(chosen) { if (chosen) requester.bringIntoView() }
            Box(
                modifier =
                    Modifier
                        .bringIntoViewRequester(requester)
                        .size(width = tabWidth, height = UiseEmojiPickerDefaults.CellSize)
                        .uiseChosen(chosen)
                        .selectable(selected = chosen, role = Role.Tab) { onSelect(index) }
                        .semantics { contentDescription = title },
                contentAlignment = Alignment.Center,
            ) {
                UiseIcon(
                    section.icon,
                    contentDescription = null,
                    tint = if (chosen) colors.onSecondaryContainer else colors.onSurfaceVariant,
                )
            }
        }
    }
}
