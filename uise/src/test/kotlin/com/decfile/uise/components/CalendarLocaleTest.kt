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

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

// The names come from the ICU of the device, which needs the native runtime of Robolectric.
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class CalendarLocaleTest {
    private fun calendarLocale(tag: String) = UiseCalendarLocale(Locale.forLanguageTag(tag))

    private val date = UiseDate(2026, 12, 9)

    @Test
    fun theFirstDayOfTheWeekIsThatOfTheLocale() {
        assertEquals(7, calendarLocale("en-US").firstDayOfWeek)
        assertEquals(1, calendarLocale("en-GB").firstDayOfWeek)
        assertEquals(1, calendarLocale("ru-RU").firstDayOfWeek)
        assertEquals(6, calendarLocale("ar-EG").firstDayOfWeek)
    }

    @Test
    fun theRegionalPreferenceWinsOverTheRegion() {
        assertEquals(1, calendarLocale("en-US-u-fw-mon").firstDayOfWeek)
        assertEquals(7, calendarLocale("en-GB-u-fw-sun").firstDayOfWeek)
    }

    @Test
    fun theNamesOfTheDaysStartWithTheFirstDayOfTheWeek() {
        assertEquals(listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"), calendarLocale("en-US").weekdayNames)
        assertEquals(listOf("S", "M", "T", "W", "T", "F", "S"), calendarLocale("en-US").narrowWeekdayNames)
        assertEquals("Пн", calendarLocale("ru-RU").weekdayNames.first())
    }

    @Test
    fun namesTheMonthsAndTheDates() {
        val english = calendarLocale("en-US")
        assertEquals("December 2026", english.monthTitle(date))
        assertEquals("Dec", english.monthName(date))
        assertEquals("Wednesday, December 9, 2026", english.fullDate(date))
        assertEquals("Dec 9", english.shortDate(date, withYear = false))
        assertEquals("Dec 9, 2026", english.shortDate(date, withYear = true))
    }

    @Test
    fun aMonthNameAloneIsInItsStandaloneForm() {
        val russian = calendarLocale("ru-RU")
        // Nominative ("декабрь") in a title, not the genitive of a date ("декабря").
        assertTrue(russian.monthTitle(date), russian.monthTitle(date).startsWith("Декабрь 2026"))
        assertTrue(russian.shortDate(date, withYear = true), russian.shortDate(date, withYear = true).contains("дек"))
    }

    @Test
    fun theDaysAreGregorianAlsoWhereTheLocaleHasAnotherCalendar() {
        assertTrue(calendarLocale("th-TH").monthTitle(date).contains("2026"))
        val persian = calendarLocale("fa-IR")
        assertTrue(persian.monthTitle(date), persian.monthTitle(date).contains(persian.number(2026)))
    }

    @Test
    fun numbersAreInTheDigitsOfTheLocale() {
        assertEquals("2026", calendarLocale("en-US").number(2026))
        assertEquals("٩", calendarLocale("ar-EG").number(9))
    }

    @Test
    fun theFirstDayOfTheWeekOfTheDeviceIsTakenUnlessTheLocaleHasOne() {
        fun merged(
            app: String,
            device: String,
        ) = withFirstDayOfWeekOf(Locale.forLanguageTag(app), Locale.forLanguageTag(device)).toLanguageTag()

        assertEquals("ru-u-fw-sun", merged("ru", "en-US-u-fw-sun"))
        assertEquals("en-US-u-fw-mon", merged("en-US-u-fw-mon", "en-US-u-fw-sat"))
        assertEquals("ru-RU", merged("ru-RU", "en-US"))
    }
}
