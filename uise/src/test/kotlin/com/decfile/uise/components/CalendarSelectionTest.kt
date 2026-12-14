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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarSelectionTest {
    private val limits = UiseCalendarLimits(minDate = day(3, month = 10), max = day(14))

    private fun day(
        day: Int,
        month: Int = 12,
    ) = UiseDate(2026, month, day)

    private fun tap(vararg dates: UiseDate) =
        dates.fold(UiseCalendarSelection()) { selection, date -> selection.tap(date, limits) }

    @Test
    fun theFirstTapIsARangeOfOneDay() {
        assertEquals(UiseCalendarSelection(day(9), day(9), pending = true), tap(day(9)))
    }

    @Test
    fun aLaterSecondTapEndsTheRange() {
        assertEquals(UiseCalendarSelection(day(9), day(12)), tap(day(9), day(12)))
    }

    @Test
    fun anEarlierSecondTapIsPutInOrder() {
        assertEquals(UiseCalendarSelection(day(4), day(9)), tap(day(9), day(4)))
    }

    @Test
    fun aSecondTapOnTheSameDayCancels() {
        assertEquals(UiseCalendarSelection(), tap(day(9), day(9)))
        assertTrue(tap(day(9), day(9)).isEmpty)
        assertEquals(UiseCalendarSelection(day(9), day(9), pending = true), tap(day(9), day(9), day(9)))
    }

    @Test
    fun aThirdTapStartsANewRange() {
        assertEquals(UiseCalendarSelection(day(2), day(2), pending = true), tap(day(9), day(12), day(2)))
        // Also on an end of the old one: the range is finished, so nothing is cancelled.
        assertEquals(UiseCalendarSelection(day(9), day(9), pending = true), tap(day(9), day(12), day(9)))
    }

    @Test
    fun aDayOutsideTheLimitsIsIgnored() {
        assertEquals(UiseCalendarSelection(), tap(day(15)))
        assertEquals(UiseCalendarSelection(), tap(day(2, month = 10)))
        assertEquals(tap(day(9)), tap(day(9), day(15)))
    }

    @Test
    fun bothLimitsCanBePicked() {
        assertEquals(UiseCalendarSelection(day(3, month = 10), day(14)), tap(day(14), day(3, month = 10)))
    }

    @Test
    fun aRangeIsCutToNewLimits() {
        val range = UiseCalendarSelection(day(1, month = 11), day(12))
        val narrower = UiseCalendarLimits(minDate = day(20, month = 11), max = day(10))
        assertEquals(UiseCalendarSelection(day(20, month = 11), day(10)), range.within(narrower))
        assertEquals(UiseCalendarSelection(), range.within(UiseCalendarLimits(day(13), day(14))))
        assertEquals(UiseCalendarSelection(), UiseCalendarSelection().within(narrower))
    }

    @Test
    fun theMonthsBetweenTheLimitsArePages() {
        assertEquals(3, limits.monthCount)
        assertEquals(day(1, month = 10), limits.monthAt(0))
        assertEquals(day(1), limits.monthAt(2))
        assertEquals(1, limits.pageOf(day(30, month = 11)))
    }

    @Test
    fun aMonthOutsideTheLimitsIsClampedToThem() {
        assertEquals(0, limits.pageOf(UiseDate(2020, 1, 1)))
        assertEquals(2, limits.pageOf(UiseDate(2030, 1, 1)))
    }

    @Test
    fun withoutAFirstDayTheCalendarGoesBackAHundredYears() {
        val open = UiseCalendarLimits(minDate = null, max = day(14))
        assertEquals(UiseDate(1926, 1, 1), open.min)
        assertEquals(100 * 12 + 12, open.monthCount)
    }

    @Test
    fun aFirstDayAfterTheLastOneIsRefused() {
        assertThrows(IllegalArgumentException::class.java) { UiseCalendarLimits(day(15), day(14)) }
    }

    @Test
    fun theGridStartsOnTheFirstDayOfTheWeek() {
        // 1 December 2026 is a Tuesday.
        fun leading(firstDayOfWeek: Int) = calendarMonthGrid(day(14), firstDayOfWeek).indexOf(day(1))
        assertEquals(1, leading(firstDayOfWeek = 1))
        assertEquals(2, leading(firstDayOfWeek = 7))
        assertEquals(3, leading(firstDayOfWeek = 6))
        assertEquals(0, leading(firstDayOfWeek = 2))
        assertEquals(6, leading(firstDayOfWeek = 3))
    }

    @Test
    fun theGridHasSixWeeksAndNothingOfOtherMonths() {
        for (month in 1..12) {
            val grid = calendarMonthGrid(day(1, month), firstDayOfWeek = 1)
            assertEquals(42, grid.size)
            assertEquals((1..day(1, month).lengthOfMonth).map { day(it, month) }, grid.filterNotNull())
        }
    }

    /** The band as one character a cell: "(" rounded start, ")" rounded end, "o" both, "-" neither, "." none. */
    private fun band(
        selection: UiseCalendarSelection,
        month: Int = 12,
        limits: UiseCalendarLimits = this.limits,
    ): String {
        val grid = calendarMonthGrid(day(1, month), firstDayOfWeek = 1)
        return calendarBand(grid, selection, limits)
            .map { cell ->
                when {
                    cell == null -> '.'
                    cell.roundStart && cell.roundEnd -> 'o'
                    cell.roundStart -> '('
                    cell.roundEnd -> ')'
                    else -> '-'
                }
            }.joinToString("")
            .chunked(7)
            .joinToString(" ")
    }

    @Test
    fun theBandIsRoundedWhereARowOrTheRangeBreaks() {
        assertEquals(
            "....... ..(---) (-----) ....... ....... .......",
            band(UiseCalendarSelection(day(9), day(20)), limits = UiseCalendarLimits(null, day(31))),
        )
    }

    @Test
    fun aRangeOfOneDayIsRound() {
        assertEquals("....... ..o.... ....... ....... ....... .......", band(tap(day(9))))
    }

    @Test
    fun aRowOfOneDayIsRound() {
        // Sunday the 6th ends a row, Monday the 7th starts the next one.
        assertEquals(
            "......o o...... ....... ....... ....... .......",
            band(UiseCalendarSelection(day(6), day(7))),
        )
    }

    @Test
    fun theBandStopsAtTheLimit() {
        assertEquals(
            "....... ..(---) ()..... ....... ....... .......",
            band(UiseCalendarSelection(day(9), day(20)), limits = UiseCalendarLimits(null, day(15))),
        )
    }

    @Test
    fun aRangeAcrossMonthsIsRoundedWhereAMonthBreaksIt() {
        // 28 November is a Saturday, 30 November a Monday, 1 December a Tuesday.
        val range = UiseCalendarSelection(day(28, month = 11), day(2))
        assertEquals("....... ....... ....... ....... .....() o......", band(range, month = 11))
        assertEquals(".()".padEnd(7, '.') + " ....... ....... ....... ....... .......", band(range))
    }

    @Test
    fun theEndsOfTheRangeAreMarked() {
        val grid = calendarMonthGrid(day(1), firstDayOfWeek = 1)
        val cells = calendarBand(grid, UiseCalendarSelection(day(9), day(12)), limits)
        assertTrue(cells[grid.indexOf(day(9))]!!.endpoint)
        assertFalse(cells[grid.indexOf(day(10))]!!.endpoint)
        assertTrue(cells[grid.indexOf(day(12))]!!.endpoint)
        assertNull(cells[grid.indexOf(day(13))])
    }

    @Test
    fun monthsAreFourInARowUntilANameDoesNotFit() {
        fun columns(widestName: Int) = calendarMonthColumns(widestName, width = 336, gap = 8, chipPadding = 32)
        assertEquals(4, columns(46))
        assertEquals(3, columns(47))
        assertEquals(3, columns(74))
        assertEquals(2, columns(75))
        assertEquals(2, columns(500))
    }
}
