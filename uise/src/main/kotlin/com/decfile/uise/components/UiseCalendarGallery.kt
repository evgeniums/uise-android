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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.decfile.uise.theme.UiseTheme
import java.util.Locale

private val GalleryToday = UiseDate(2026, 12, 14)
private val GalleryDayTab = UiseCalendarTab(UiseCalendarMode.Day, "Go to date")
private val GalleryRangeTab = UiseCalendarTab(UiseCalendarMode.Range, "Clear history", confirmText = "Clear history")
private val GalleryTabs = listOf(GalleryDayTab, GalleryRangeTab)

/**
 * [UiseCalendar] as the sheet shows it, on 14 December 2026:
 * - picking a day, with today marked;
 * - a range across weeks;
 * - a range across two months, in Russian, whose weeks start on Monday;
 * - the first tap of a range on the only tab, in the month of the first day that can be picked;
 * - the list of months and years.
 */
@Composable
internal fun UiseCalendarGallery() {
    val spacing = UiseTheme.spacing
    Surface(color = UiseTheme.colors.surface) {
        Column(modifier = Modifier.padding(vertical = spacing.md), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            GalleryCalendar(GalleryTabs, tab = 0)
            GalleryCalendar(GalleryTabs, tab = 1, from = UiseDate(2026, 12, 9), to = UiseDate(2026, 12, 14))
            GalleryCalendar(
                GalleryTabs,
                tab = 1,
                from = UiseDate(2026, 11, 28),
                to = UiseDate(2026, 12, 2),
                locale = Locale.forLanguageTag("ru-RU"),
            )
            GalleryCalendar(
                listOf(GalleryRangeTab),
                tab = 0,
                minDate = UiseDate(2026, 12, 3),
                from = UiseDate(2026, 12, 5),
                pending = true,
            )
            GalleryCalendar(GalleryTabs, tab = 0, chooserOpen = true, minDate = UiseDate(2025, 5, 20))
        }
    }
}

@Composable
private fun GalleryCalendar(
    tabs: List<UiseCalendarTab>,
    tab: Int,
    minDate: UiseDate? = null,
    from: UiseDate? = null,
    to: UiseDate? = from,
    pending: Boolean = false,
    chooserOpen: Boolean = false,
    locale: Locale = UiseCalendarDefaults.locale(),
) {
    val state =
        remember {
            UiseCalendarState(
                initialLimits = UiseCalendarLimits(minDate, GalleryToday),
                initialTab = tab,
                initialMonth = GalleryToday,
                initialSelection = UiseCalendarSelection(from, to, pending),
                initialChooserOpen = chooserOpen,
            )
        }
    // The colour and shape of the sheet.
    Surface(color = UiseTheme.colors.surfaceContainerLow, shape = UiseTheme.shapes.extraLargeShape) {
        UiseCalendar(
            state = state,
            tabs = tabs,
            onDayPicked = {},
            onRangeConfirmed = { _, _ -> },
            modifier = Modifier.padding(top = UiseTheme.spacing.sm),
            onClose = {},
            today = GalleryToday,
            locale = locale,
        )
    }
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "ar")
@Composable
private fun UiseCalendarGalleryPreview() {
    UiseTheme { UiseCalendarGallery() }
}
