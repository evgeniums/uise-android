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

import androidx.compose.runtime.Immutable

/*
 * The logic of the calendar, free of Compose UI: what can be picked, how taps make a range, the days of a month page
 * and the shape of the band that shows a range.
 */

internal const val CALENDAR_ROWS = 6
internal const val CALENDAR_COLUMNS = 7

/** How far back a calendar goes when the caller gives no first day. */
private const val DEFAULT_YEARS_BACK = 100

/**
 * The first and the last day that can be picked, both included, and the months between them as pages.
 *
 * @param minDate null for no limit of the caller: the calendar then goes back [DEFAULT_YEARS_BACK] years.
 */
@Immutable
internal data class UiseCalendarLimits(
    val minDate: UiseDate?,
    val max: UiseDate,
) {
    val min: UiseDate = minDate ?: UiseDate(max.year - DEFAULT_YEARS_BACK, 1, 1)

    init {
        require(min <= max) { "the first day $min is after the last day $max" }
    }

    operator fun contains(date: UiseDate): Boolean = date >= min && date <= max

    val monthCount: Int get() = min.monthsUntil(max) + 1

    /** The first day of the month shown on [page]. */
    fun monthAt(page: Int): UiseDate = min.firstOfMonth.plusMonths(page)

    /** The page that shows the month of [date]; the first or the last one for a month outside the limits. */
    fun pageOf(date: UiseDate): Int = min.monthsUntil(date).coerceIn(0, monthCount - 1)
}

/**
 * A range of days being picked, as on the desktop:
 *
 * - the first tap is already a range of that one day, [pending] its other end;
 * - the second tap ends it, in either order; on the same day it cancels it instead;
 * - the next tap starts a new range.
 */
@Immutable
internal data class UiseCalendarSelection(
    val from: UiseDate? = null,
    val to: UiseDate? = null,
    val pending: Boolean = false,
) {
    val isEmpty: Boolean get() = from == null

    fun tap(
        date: UiseDate,
        limits: UiseCalendarLimits,
    ): UiseCalendarSelection {
        if (date !in limits) return this
        val anchor = from
        return when {
            !pending || anchor == null -> UiseCalendarSelection(date, date, pending = true)
            date == anchor -> UiseCalendarSelection()
            else -> UiseCalendarSelection(minOf(anchor, date), maxOf(anchor, date))
        }
    }

    /** This range cut to [limits]; empty when nothing of it is inside them. */
    fun within(limits: UiseCalendarLimits): UiseCalendarSelection {
        val start = from ?: return this
        val end = to ?: start
        if (end < limits.min || start > limits.max) return UiseCalendarSelection()
        return copy(from = maxOf(start, limits.min), to = minOf(end, limits.max))
    }
}

/**
 * The cells of the page of [month], row by row: [CALENDAR_ROWS] rows of [CALENDAR_COLUMNS], so that every month has
 * the same height. The cells that belong to the months around it are null.
 *
 * @param firstDayOfWeek the day of the first column, 1 (Monday) to 7 (Sunday).
 */
internal fun calendarMonthGrid(
    month: UiseDate,
    firstDayOfWeek: Int,
): List<UiseDate?> {
    val first = month.firstOfMonth
    val leading = (first.dayOfWeek - firstDayOfWeek).mod(CALENDAR_COLUMNS)
    return List(CALENDAR_ROWS * CALENDAR_COLUMNS) { index ->
        val day = index - leading + 1
        if (day in 1..first.lengthOfMonth) first.copy(day = day) else null
    }
}

/**
 * A cell of a range: where the band behind it is rounded, and whether it is an end of the range. "Start" and "end" are
 * those of the reading direction, so a layout that is right to left mirrors the band by itself.
 */
@Immutable
internal data class UiseCalendarBandCell(
    val roundStart: Boolean,
    val roundEnd: Boolean,
    val endpoint: Boolean,
)

/**
 * The band of [selection] over the cells of [grid]; null where there is none. The band covers only days that can be
 * picked, and is rounded where a row or the range breaks.
 */
internal fun calendarBand(
    grid: List<UiseDate?>,
    selection: UiseCalendarSelection,
    limits: UiseCalendarLimits,
): List<UiseCalendarBandCell?> {
    val from = selection.from
    val to = selection.to ?: from

    fun inBand(index: Int): Boolean {
        val date = grid.getOrNull(index) ?: return false
        return from != null && to != null && date in limits && date >= from && date <= to
    }

    return List(grid.size) { index ->
        if (!inBand(index)) {
            null
        } else {
            val column = index % CALENDAR_COLUMNS
            UiseCalendarBandCell(
                roundStart = column == 0 || !inBand(index - 1),
                roundEnd = column == CALENDAR_COLUMNS - 1 || !inBand(index + 1),
                endpoint = grid[index] == from || grid[index] == to,
            )
        }
    }
}
