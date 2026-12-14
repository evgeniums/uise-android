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

package com.decfile.uise.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.decfile.uise.components.UiseCalendarMode
import com.decfile.uise.components.UiseCalendarSheet
import com.decfile.uise.components.UiseCalendarTab
import com.decfile.uise.components.UiseDate
import com.decfile.uise.theme.UiseTheme

private enum class CalendarDemo(val title: String) {
    GoTo("Go to date"),
    Both("Both tabs"),
    Clear("Clear range"),
}

/** The calendar as the two uses of a chat open it: going to a day, and picking the days to clear. */
@Composable
internal fun CalendarScreen() {
    var open by rememberSaveable { mutableStateOf<CalendarDemo?>(null) }
    var limited by rememberSaveable { mutableStateOf(false) }
    var lastMonth by rememberSaveable { mutableStateOf(false) }
    var result by rememberSaveable { mutableStateOf("Nothing picked") }
    val today = UiseDate.today()

    val goTo = UiseCalendarTab(UiseCalendarMode.Day, "Go to date")
    val clear = UiseCalendarTab(UiseCalendarMode.Range, "Clear history", confirmText = "Clear history")

    CatalogScreen {
        Row(horizontalArrangement = Arrangement.spacedBy(UiseTheme.spacing.sm)) {
            Button(onClick = { open = CalendarDemo.GoTo }) { Text(CalendarDemo.GoTo.title) }
            Button(onClick = { open = CalendarDemo.Both }) { Text(CalendarDemo.Both.title) }
        }
        Button(onClick = { open = CalendarDemo.Clear }) { Text(CalendarDemo.Clear.title) }
        SwitchRow("First day 3 months ago", limited) { limited = it }
        SwitchRow("Open on last month", lastMonth) { lastMonth = it }
        SectionTitle("Last result")
        Text(result)
    }

    val demo = open ?: return
    UiseCalendarSheet(
        tabs =
            when (demo) {
                CalendarDemo.GoTo -> listOf(goTo)
                CalendarDemo.Both -> listOf(goTo, clear)
                CalendarDemo.Clear -> listOf(clear)
            },
        maxDate = today,
        onDayPicked = {
            result = "Day: $it"
            open = null
        },
        onRangeConfirmed = { from, to ->
            // A range up to today has an open end for the caller to handle; the calendar gives the day itself.
            result = "Range: $from to $to" + if (to == today) " (ends today)" else ""
            open = null
        },
        onDismiss = {
            result = "Dismissed: nothing picked"
            open = null
        },
        minDate = if (limited) today.plusMonths(-3) else null,
        initialMonth = if (lastMonth) today.plusMonths(-1) else today,
        today = today,
    )
}
