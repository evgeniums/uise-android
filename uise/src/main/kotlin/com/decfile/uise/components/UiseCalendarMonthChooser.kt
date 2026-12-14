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

package com.decfile.uise.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.decfile.uise.theme.UiseTheme

private const val MONTHS = 12

/** What a chip keeps free left and right of its label. */
private val CHIP_PADDING = 32.dp

/**
 * Months in a row of chips: four, or fewer where a name would not fit its chip, as some do in large type. All three
 * numbers of columns fill their rows.
 */
internal fun calendarMonthColumns(
    widestName: Int,
    width: Int,
    gap: Int,
    chipPadding: Int,
): Int = listOf(4, 3).firstOrNull { (width - gap * (it - 1)) / it - chipPadding >= widestName } ?: 2

/** Every year within the limits with its twelve months: one tap goes straight to any of them. */
@Composable
internal fun UiseCalendarMonthChooser(
    state: UiseCalendarState,
    names: UiseCalendarLocale,
    modifier: Modifier = Modifier,
) {
    val spacing = UiseTheme.spacing
    val limits = state.limits
    val shown = remember { state.shownMonth }
    // Two items a year: its heading, which stays on top while its months pass, and the months.
    val list = rememberLazyListState(initialFirstVisibleItemIndex = 2 * (shown.year - limits.min.year))
    val measurer = rememberTextMeasurer()
    val style = UiseTheme.typography.material.labelLarge
    val widest =
        (1..MONTHS).maxOf { measurer.measure(names.monthName(UiseDate(2000, it, 1)), style, maxLines = 1).size.width }

    BoxWithConstraints(modifier = modifier.padding(horizontal = spacing.md)) {
        val columns =
            with(LocalDensity.current) {
                calendarMonthColumns(widest, constraints.maxWidth, spacing.sm.roundToPx(), CHIP_PADDING.roundToPx())
            }
        LazyColumn(state = list) {
            for (year in limits.min.year..limits.max.year) {
                stickyHeader(key = "year $year") {
                    Text(
                        text = names.number(year),
                        style = UiseTheme.typography.material.titleSmall,
                        color = UiseTheme.colors.onSurface,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .background(UiseTheme.colors.surfaceContainerLow)
                                .padding(top = spacing.md, bottom = spacing.xs)
                                .semantics { heading() },
                    )
                }
                item(key = year) {
                    MonthChips(year, columns, shown, state, names)
                }
            }
        }
    }
}

@Composable
private fun MonthChips(
    year: Int,
    columns: Int,
    shown: UiseDate,
    state: UiseCalendarState,
    names: UiseCalendarLocale,
) {
    val limits = state.limits
    Column(Modifier.fillMaxWidth()) {
        for (first in 1..MONTHS step columns) {
            Row(horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm)) {
                for (number in first until first + columns) {
                    val month = UiseDate(year, number, 1)
                    val title = names.monthTitle(month)
                    FilterChip(
                        selected = month == shown,
                        onClick = { state.showMonth(month) },
                        enabled = month >= limits.min.firstOfMonth && month <= limits.max,
                        label = {
                            Text(
                                text = names.monthName(month),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                // Read as the month with its year; the chip takes it as its own name.
                                modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = title },
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
