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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.decfile.uise.R
import com.decfile.uise.theme.UiseTheme

/** The names of the days of the week, and under them the months, a swipe apart. */
@Composable
internal fun UiseCalendarDays(
    state: UiseCalendarState,
    names: UiseCalendarLocale,
    mode: UiseCalendarMode,
    today: UiseDate,
    weekdayHeight: Dp,
    onDayClick: (UiseDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        val cell = min(UiseCalendarDefaults.CellSize, maxWidth / CALENDAR_COLUMNS)
        val width = cell * CALENDAR_COLUMNS
        Column(Modifier.width(width)) {
            WeekdayRow(names, cell, weekdayHeight)
            HorizontalPager(
                state = state.pager,
                modifier = Modifier.width(width).height(UiseCalendarDefaults.CellSize * CALENDAR_ROWS),
            ) { page ->
                val limits = state.limits
                val month = limits.monthAt(page)
                val grid = remember(month, names.firstDayOfWeek) { calendarMonthGrid(month, names.firstDayOfWeek) }
                val selection =
                    if (mode == UiseCalendarMode.Range) state.selection else UiseCalendarSelection()
                val band = calendarBand(grid, selection, limits)
                Column {
                    for (row in 0 until CALENDAR_ROWS) {
                        Row {
                            for (column in 0 until CALENDAR_COLUMNS) {
                                val index = row * CALENDAR_COLUMNS + column
                                val date = grid[index]
                                if (date == null) {
                                    Box(Modifier.size(cell, UiseCalendarDefaults.CellSize))
                                } else {
                                    DayCell(
                                        date = date,
                                        names = names,
                                        width = cell,
                                        enabled = date in limits,
                                        today = date == today,
                                        band = band[index],
                                        onClick = { onDayClick(date) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekdayRow(
    names: UiseCalendarLocale,
    cell: Dp,
    height: Dp,
) {
    val style: TextStyle = UiseTheme.typography.material.labelMedium
    val measurer = rememberTextMeasurer()
    val available = with(LocalDensity.current) { (cell - UiseTheme.spacing.xs).roundToPx() }
    // Some languages have whole words as their short names, which do not fit a column.
    val fits = names.weekdayNames.all { measurer.measure(it, style, maxLines = 1).size.width <= available }
    val labels = if (fits) names.weekdayNames else names.narrowWeekdayNames
    // Every day says its day of the week, so the column heads are not read.
    Row(Modifier.height(height).clearAndSetSemantics {}, verticalAlignment = Alignment.CenterVertically) {
        for (label in labels) {
            Text(
                text = label,
                style = style,
                color = UiseTheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.width(cell),
            )
        }
    }
}

@Composable
private fun DayCell(
    date: UiseDate,
    names: UiseCalendarLocale,
    width: Dp,
    enabled: Boolean,
    today: Boolean,
    band: UiseCalendarBandCell?,
    onClick: () -> Unit,
) {
    val colors = UiseTheme.colors
    // The mark keeps the same room left and right also in a narrow column, so the rounded band fits around it.
    val mark = min(UiseCalendarDefaults.MarkSize, width - 8.dp)
    val side = (width - mark) / 2
    val upright = (UiseCalendarDefaults.CellSize - mark) / 2
    val description =
        if (today) {
            stringResource(R.string.uise_calendar_today, names.fullDate(date))
        } else {
            names.fullDate(date)
        }
    val inRange = band != null
    Box(
        modifier =
            Modifier
                .size(width, UiseCalendarDefaults.CellSize)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = UiseCalendarDefaults.MarkSize / 2),
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ).semantics {
                    contentDescription = description
                    selected = inRange
                },
        contentAlignment = Alignment.Center,
    ) {
        if (band != null) {
            val radius = mark / 2
            val start = if (band.roundStart) radius else 0.dp
            val end = if (band.roundEnd) radius else 0.dp
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (band.roundStart) side else 0.dp,
                        end = if (band.roundEnd) side else 0.dp,
                        top = upright,
                        bottom = upright,
                    ).background(
                        colors.primaryContainer,
                        RoundedCornerShape(topStart = start, topEnd = end, bottomEnd = end, bottomStart = start),
                    ),
            )
        }
        val endpoint = band?.endpoint == true
        Box(
            Modifier
                .size(mark)
                .background(if (endpoint) colors.primary else Color.Transparent, CircleShape)
                .border(1.dp, if (today && !endpoint) colors.primary else Color.Transparent, CircleShape),
        )
        Text(
            text = names.number(date.day),
            style = UiseTheme.typography.material.bodyLarge,
            color =
                when {
                    endpoint -> colors.onPrimary
                    inRange -> colors.onPrimaryContainer
                    !enabled -> colors.onSurface.copy(alpha = UiseListRowDefaults.DisabledAlpha)
                    today -> colors.primary
                    else -> colors.onSurface
                },
            // The cell has the whole date as its name.
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}
