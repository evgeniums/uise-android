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
import org.junit.Test
import java.util.Locale

class CountTextTest {
    private fun text(
        count: Long,
        locale: Locale = Locale.US,
    ) = uiseCountText(count, locale)

    @Test
    fun countsBelowAThousandAreShownAsTheyAre() {
        assertEquals("0", text(0))
        assertEquals("1", text(1))
        assertEquals("100", text(100))
        assertEquals("999", text(999))
    }

    @Test
    fun thousandsHaveOneDecimalBelowTenOfThem() {
        assertEquals("1.0K", text(1_000))
        assertEquals("1.2K", text(1_234))
        assertEquals("9.9K", text(9_949))
    }

    @Test
    fun aTieRoundsAsItDoesOnTheDesktop() {
        assertEquals("1.2K", text(1_250))
        assertEquals("1.4K", text(1_350))
        assertEquals("9.9K", text(9_950))
    }

    @Test
    fun whatWouldRoundToTenPointZeroIsWrittenWhole() {
        assertEquals("10K", text(9_951))
        assertEquals("10K", text(9_999))
        assertEquals("10M", text(9_950_001))
    }

    @Test
    fun largerThousandsAreWhole() {
        assertEquals("10K", text(10_000))
        assertEquals("13K", text(12_500))
        assertEquals("999K", text(999_499))
    }

    @Test
    fun millionsStartWhereThousandsWouldReachAThousand() {
        assertEquals("1.0M", text(999_500))
        assertEquals("1.5M", text(1_500_000))
        assertEquals("12M", text(12_000_000))
        assertEquals("1234M", text(1_234_000_000))
    }

    @Test
    fun digitsAndSeparatorAreThoseOfTheLocale() {
        val arabicDigits = Locale.forLanguageTag("ar-EG-u-nu-arab")
        assertEquals("١٢", text(12, arabicDigits))
        assertEquals("1,2K", text(1_234, Locale.forLanguageTag("ru-RU")))
    }
}
