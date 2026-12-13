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

class BadgeTextTest {
    private fun text(count: Int, locale: Locale = Locale.US) = badgeText(count, locale, "%1\$s+")

    @Test
    fun countsUpToTheMaximumAreShownAsTheyAre() {
        assertEquals("0", text(0))
        assertEquals("1", text(1))
        assertEquals("99", text(99))
    }

    @Test
    fun countsAboveTheMaximumAreCut() {
        assertEquals("99+", text(100))
        assertEquals("99+", text(Int.MAX_VALUE))
    }

    @Test
    fun digitsAreThoseOfTheLocale() {
        val arabicDigits = Locale.forLanguageTag("ar-EG-u-nu-arab")
        assertEquals("١٢", text(12, arabicDigits))
        assertEquals("٩٩+", text(500, arabicDigits))
    }
}
