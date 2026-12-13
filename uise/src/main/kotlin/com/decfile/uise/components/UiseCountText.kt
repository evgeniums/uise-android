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

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

private const val THOUSAND = 1_000L
private const val MILLION = 1_000_000L

/** From here on a count rounds to a thousand thousands, so it is shown in millions. */
private const val MILLIONS_FROM = 999_500L

/** The largest number of a unit that is written with a decimal; anything above it would round to "10.0". */
private const val ONE_DECIMAL_UP_TO = 9.95

/**
 * A [count] in a few characters: the number itself up to 999, then thousands with "K" and from 999,500 millions with
 * "M", with one decimal up to 9.95 of the unit ("1.2K", "12K", "1.0M"). Digits and the decimal separator are those of
 * [locale]; the units are not translated. For a screen reader give the exact number instead.
 */
fun uiseCountText(
    count: Long,
    locale: Locale,
): String =
    when {
        count >= MILLIONS_FROM -> abbreviated(count.toDouble() / MILLION, "M", locale)
        count >= THOUSAND -> abbreviated(count.toDouble() / THOUSAND, "K", locale)
        else -> NumberFormat.getIntegerInstance(locale).format(count)
    }

private fun abbreviated(
    scaled: Double,
    unit: String,
    locale: Locale,
): String {
    val format = NumberFormat.getNumberInstance(locale)
    format.isGroupingUsed = false
    val number =
        if (scaled <= ONE_DECIMAL_UP_TO) {
            format.minimumFractionDigits = 1
            format.maximumFractionDigits = 1
            // Ties go to the even digit, as printf in C does; String.format would round 1.25 up.
            format.format(BigDecimal(scaled).setScale(1, RoundingMode.HALF_EVEN))
        } else {
            format.maximumFractionDigits = 0
            format.format((scaled + 0.5).toLong())
        }
    return number + unit
}
