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
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.TimeZone

class UiseDateTest {
    @Test
    fun countsDaysAsJavaTimeDoesFrom1900To2100() {
        var expected = LocalDate.of(1900, 1, 1)
        val end = LocalDate.of(2100, 12, 31)
        while (expected <= end) {
            val date = UiseDate(expected.year, expected.monthValue, expected.dayOfMonth)
            assertEquals(expected.toEpochDay(), date.epochDay)
            assertEquals(date, UiseDate.fromEpochDay(expected.toEpochDay()))
            assertEquals(expected.dayOfWeek.value, date.dayOfWeek)
            assertEquals(expected.lengthOfMonth(), date.lengthOfMonth)
            expected = expected.plusDays(1)
        }
    }

    @Test
    fun convertsToJavaTimeAndBack() {
        val date = UiseDate(2024, 2, 29)
        assertEquals(LocalDate.of(2024, 2, 29), date.toLocalDate())
        assertEquals(date, date.toLocalDate().toUiseDate())
    }

    @Test
    fun aDayThatDoesNotExistIsRefused() {
        assertThrows(IllegalArgumentException::class.java) { UiseDate(2026, 2, 29) }
        assertThrows(IllegalArgumentException::class.java) { UiseDate(2026, 13, 1) }
        assertThrows(IllegalArgumentException::class.java) { UiseDate(2026, 4, 31) }
    }

    @Test
    fun addingMonthsStaysInTheTargetMonth() {
        assertEquals(UiseDate(2026, 2, 28), UiseDate(2026, 1, 31).plusMonths(1))
        assertEquals(UiseDate(2024, 2, 29), UiseDate(2024, 3, 31).plusMonths(-1))
        assertEquals(UiseDate(2027, 1, 15), UiseDate(2026, 12, 15).plusMonths(1))
        assertEquals(UiseDate(2025, 12, 1), UiseDate(2026, 1, 1).plusMonths(-1))
        assertEquals(-13, UiseDate(2026, 1, 31).monthsUntil(UiseDate(2024, 12, 1)))
    }

    @Test
    fun comparesByYearThenMonthThenDay() {
        assertTrue(UiseDate(2025, 12, 31) < UiseDate(2026, 1, 1))
        assertTrue(UiseDate(2026, 1, 31) < UiseDate(2026, 2, 1))
        assertTrue(UiseDate(2026, 2, 1) < UiseDate(2026, 2, 2))
    }

    @Test
    fun todayIsTheDayOfTheTimeZone() {
        // 2026-12-14 23:30 UTC
        val now = UiseDate(2026, 12, 14).epochDay * 86_400_000L + (23 * 60 + 30) * 60_000L
        assertEquals(UiseDate(2026, 12, 14), UiseDate.today(now, TimeZone.getTimeZone("UTC")))
        assertEquals(UiseDate(2026, 12, 15), UiseDate.today(now, TimeZone.getTimeZone("GMT+01:00")))
        assertEquals(UiseDate(2026, 12, 14), UiseDate.today(now, TimeZone.getTimeZone("GMT-11:00")))
    }
}
