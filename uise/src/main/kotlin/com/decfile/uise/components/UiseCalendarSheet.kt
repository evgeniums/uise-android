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

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.decfile.uise.theme.UiseTheme
import java.util.Locale

/**
 * [UiseCalendar] in a bottom sheet. It does not close itself: remove it from the composition in [onDayPicked],
 * [onRangeConfirmed] and [onDismiss]. Every time it is composed anew it starts over.
 *
 * @param tabs the tabs, named by the caller; see [UiseCalendar].
 * @param maxDate the last day that can be picked.
 * @param onDayPicked a day was tapped on a [UiseCalendarMode.Day] tab.
 * @param onRangeConfirmed the confirm button of a [UiseCalendarMode.Range] tab; both days are included.
 * @param onDismiss the close button, the back button, a tap outside or a swipe down. Nothing was picked.
 * @param initialTab the index of the tab to open.
 * @param minDate the first day that can be picked; null lets the calendar go back a hundred years.
 * @param initialMonth any day of the month to show first.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UiseCalendarSheet(
    tabs: List<UiseCalendarTab>,
    maxDate: UiseDate,
    onDayPicked: (UiseDate) -> Unit,
    onRangeConfirmed: (from: UiseDate, to: UiseDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    initialTab: Int = 0,
    minDate: UiseDate? = null,
    initialMonth: UiseDate = maxDate,
    today: UiseDate = UiseDate.today(),
    locale: Locale = UiseCalendarDefaults.locale(),
) {
    val state = rememberUiseCalendarState(maxDate, minDate, initialMonth, initialTab)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        // All of it or nothing: half a calendar is of no use.
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
        containerColor = UiseTheme.colors.surfaceContainerLow,
    ) {
        UiseCalendar(
            state = state,
            tabs = tabs,
            onDayPicked = onDayPicked,
            onRangeConfirmed = onRangeConfirmed,
            onClose = onDismiss,
            today = today,
            locale = locale,
        )
    }
}
