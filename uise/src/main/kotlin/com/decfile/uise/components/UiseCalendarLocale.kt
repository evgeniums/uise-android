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

import android.icu.text.DateFormat
import android.icu.text.DisplayContext
import android.icu.text.NumberFormat
import android.icu.util.Calendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import java.util.Date
import java.util.Locale

private const val MILLIS_PER_DAY = 86_400_000L

/**
 * The names and formats of a calendar in [locale], from the ICU data of the device.
 *
 * The days are always Gregorian, also for a locale whose own calendar is another one (Thai, Persian), because that is
 * what [UiseDate] counts; the names, the digits and the first day of the week are those of the locale.
 */
internal class UiseCalendarLocale(
    locale: Locale,
) {
    private val gregorian: ULocale = ULocale.forLocale(locale).setKeywordValue("calendar", "gregorian")

    /** 1 (Monday) to 7 (Sunday). Android 14 and later also follow the regional preference of the user here. */
    val firstDayOfWeek: Int = toIso(Calendar.getInstance(gregorian).firstDayOfWeek)

    /** Short names of the days of the week, in the order of the columns. */
    val weekdayNames: List<String> = weekdays("ccc")

    /** The narrow names, one or two letters, for where the short ones do not fit. */
    val narrowWeekdayNames: List<String> = weekdays("ccccc")

    private val numbers =
        NumberFormat.getIntegerInstance(gregorian).apply { isGroupingUsed = false }

    private val monthTitleFormat = format("yMMMM")
    private val monthNameFormat = format("LLL")
    private val fullDateFormat = format("yMMMMEEEEd")
    private val dayMonthFormat = format("dMMM")
    private val dayMonthYearFormat = format("yMMMd")

    /** The month and the year, such as "December 2026". */
    fun monthTitle(month: UiseDate): String = monthTitleFormat.format(month.toDate())

    /** The short name of the month alone, such as "Dec". */
    fun monthName(month: UiseDate): String = monthNameFormat.format(month.toDate())

    /** A day of the month or a year, in the digits of the locale. */
    fun number(value: Int): String = numbers.format(value.toLong())

    /** A date in full with the day of the week, for a screen reader. */
    fun fullDate(date: UiseDate): String = fullDateFormat.format(date.toDate())

    /** A date in a few characters, such as "9 Dec" or "9 Dec 2026". */
    fun shortDate(
        date: UiseDate,
        withYear: Boolean,
    ): String = (if (withYear) dayMonthYearFormat else dayMonthFormat).format(date.toDate())

    private fun format(skeleton: String): DateFormat =
        DateFormat.getInstanceForSkeleton(skeleton, gregorian).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            setContext(DisplayContext.CAPITALIZATION_FOR_STANDALONE)
        }

    private fun weekdays(skeleton: String): List<String> {
        val format = format(skeleton)
        // 2024-01-01 was a Monday.
        val monday = UiseDate(2024, 1, 1)
        return List(CALENDAR_COLUMNS) { column ->
            val day = (firstDayOfWeek - 1 + column) % CALENDAR_COLUMNS
            format.format(monday.plusDays(day.toLong()).toDate())
        }
    }

    private fun UiseDate.toDate(): Date = Date(epochDay * MILLIS_PER_DAY)

    private fun toIso(icuDay: Int): Int = (icuDay - Calendar.MONDAY).mod(CALENDAR_COLUMNS) + 1
}
