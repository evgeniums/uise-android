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

import androidx.annotation.RequiresApi
import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.util.TimeZone

private const val MONTHS_IN_YEAR = 12
private const val DAYS_IN_WEEK = 7
private const val MILLIS_PER_DAY = 86_400_000L

/** Days between 0000-03-01 and 1970-01-01, and the length of the 400 year cycle of the Gregorian calendar. */
private const val DAYS_TO_EPOCH = 719_468L
private const val DAYS_PER_ERA = 146_097L

/**
 * A day of the Gregorian calendar without a time or a time zone: what a calendar gives and takes. Turning it into an
 * instant is the caller's work.
 *
 * On Android 8 and later it converts to and from `java.time.LocalDate` with [toLocalDate] and [toUiseDate].
 *
 * @param month 1 (January) to 12.
 * @param day 1 to the length of the month.
 */
@Immutable
data class UiseDate(
    val year: Int,
    val month: Int,
    val day: Int,
) : Comparable<UiseDate> {
    init {
        require(month in 1..MONTHS_IN_YEAR) { "month $month" }
        require(day in 1..monthLength(year, month)) { "day $day of month $month of $year" }
    }

    /** Days since 1970-01-01. */
    val epochDay: Long
        get() {
            // The year is counted from March, so that the leap day is its last day.
            val shifted = (if (month <= 2) year - 1 else year).toLong()
            val era = shifted.floorDiv(400L)
            val yearOfEra = shifted - era * 400
            val dayOfYear = (153 * ((month + 9) % MONTHS_IN_YEAR) + 2) / 5 + day - 1
            val dayOfEra = yearOfEra * 365 + yearOfEra / 4 - yearOfEra / 100 + dayOfYear
            return era * DAYS_PER_ERA + dayOfEra - DAYS_TO_EPOCH
        }

    /** 1 (Monday) to 7 (Sunday), as ISO 8601 counts. */
    val dayOfWeek: Int
        // 1970-01-01 was a Thursday.
        get() = (epochDay + 3).mod(DAYS_IN_WEEK) + 1

    val lengthOfMonth: Int get() = monthLength(year, month)

    val firstOfMonth: UiseDate get() = if (day == 1) this else copy(day = 1)

    fun plusDays(days: Long): UiseDate = fromEpochDay(epochDay + days)

    /** The same day [months] later; the last day of that month when it is shorter. */
    fun plusMonths(months: Int): UiseDate {
        val index = year * MONTHS_IN_YEAR + (month - 1) + months
        val newYear = index.floorDiv(MONTHS_IN_YEAR)
        val newMonth = index.mod(MONTHS_IN_YEAR) + 1
        return UiseDate(newYear, newMonth, minOf(day, monthLength(newYear, newMonth)))
    }

    /** Months from the month of this day to the month of [other], whatever the days of the month are. */
    fun monthsUntil(other: UiseDate): Int = (other.year - year) * MONTHS_IN_YEAR + (other.month - month)

    override fun compareTo(other: UiseDate): Int = compareValuesBy(this, other, { it.year }, { it.month }, { it.day })

    companion object {
        fun fromEpochDay(epochDay: Long): UiseDate {
            val shifted = epochDay + DAYS_TO_EPOCH
            val era = shifted.floorDiv(DAYS_PER_ERA)
            val dayOfEra = shifted - era * DAYS_PER_ERA
            val yearOfEra = (dayOfEra - dayOfEra / 1460 + dayOfEra / 36524 - dayOfEra / 146096) / 365
            val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
            val marchMonth = (5 * dayOfYear + 2) / 153
            val day = (dayOfYear - (153 * marchMonth + 2) / 5 + 1).toInt()
            val month = (if (marchMonth < 10) marchMonth + 3 else marchMonth - 9).toInt()
            val year = (yearOfEra + era * 400).toInt() + if (month <= 2) 1 else 0
            return UiseDate(year, month, day)
        }

        /** The day it is at [nowMillis] in [timeZone]: today on this device by default. */
        fun today(
            nowMillis: Long = System.currentTimeMillis(),
            timeZone: TimeZone = TimeZone.getDefault(),
        ): UiseDate = fromEpochDay((nowMillis + timeZone.getOffset(nowMillis)).floorDiv(MILLIS_PER_DAY))
    }
}

private fun monthLength(
    year: Int,
    month: Int,
): Int =
    when (month) {
        2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }

@RequiresApi(26)
fun UiseDate.toLocalDate(): LocalDate = LocalDate.of(year, month, day)

@RequiresApi(26)
fun LocalDate.toUiseDate(): UiseDate = UiseDate(year, monthValue, dayOfMonth)
