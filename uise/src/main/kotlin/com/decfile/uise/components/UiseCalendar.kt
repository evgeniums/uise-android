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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.decfile.uise.R
import com.decfile.uise.theme.UiseTheme
import kotlinx.coroutines.launch
import java.util.Locale

/** What a tab of a calendar picks. */
enum class UiseCalendarMode {
    /** One day: a tap on it picks it. */
    Day,

    /** A range of days, which a button confirms. */
    Range,
}

/**
 * One tab of a calendar.
 *
 * @param title the name of the tab; with only one tab it is the heading of the calendar.
 * @param confirmText the label of the button that confirms a range, "OK" when null. Not used by [UiseCalendarMode.Day].
 */
@Immutable
class UiseCalendarTab(
    val mode: UiseCalendarMode,
    val title: String,
    val confirmText: String? = null,
)

/** Defaults of [UiseCalendar]. */
object UiseCalendarDefaults {
    /** The height of a day, and its width where the screen is wide enough. */
    val CellSize = 48.dp

    /** The circle behind an end of a range or around today. */
    val MarkSize = 40.dp

    val WeekdayRowHeight = 32.dp

    /**
     * The first locale of the app, with the first day of the week the user chose for the device where Android has that
     * setting (14 and later).
     */
    @Composable
    fun locale(): Locale = withFirstDayOfWeekOf(LocalConfiguration.current.locales[0])
}

/** [locale] with the first day of the week that [device] prefers, unless [locale] says one itself. */
internal fun withFirstDayOfWeekOf(
    locale: Locale,
    device: Locale = Locale.getDefault(Locale.Category.FORMAT),
): Locale {
    val preferred = device.getUnicodeLocaleType("fw")
    if (preferred == null || locale.getUnicodeLocaleType("fw") != null) return locale
    return Locale.Builder().setLocale(locale).setUnicodeLocaleKeyword("fw", preferred).build()
}

/** What a [UiseCalendar] shows: the tab, the month, the range being picked. Made by [rememberUiseCalendarState]. */
@Stable
class UiseCalendarState internal constructor(
    initialLimits: UiseCalendarLimits,
    initialTab: Int,
    initialMonth: UiseDate,
    initialSelection: UiseCalendarSelection = UiseCalendarSelection(),
    initialChooserOpen: Boolean = false,
) {
    internal var limits by mutableStateOf(initialLimits)
        private set

    /** The months, one a page; it is what knows the month shown. */
    internal val pager = PagerState(currentPage = initialLimits.pageOf(initialMonth)) { limits.monthCount }

    /** The index of the selected tab. */
    var tab by mutableIntStateOf(initialTab)
        private set

    internal var selection by mutableStateOf(initialSelection.within(initialLimits))
        private set

    /** The list of months and years is shown in place of the days. */
    var isMonthChooserOpen by mutableStateOf(initialChooserOpen)
        internal set

    /** The first day of the month shown. */
    val shownMonth: UiseDate get() = limits.monthAt(pager.currentPage)

    val rangeFrom: UiseDate? get() = selection.from

    val rangeTo: UiseDate? get() = selection.to

    /** Selects a tab; another one than before drops the range. */
    fun selectTab(index: Int) {
        if (index == tab) return
        tab = index
        selection = UiseCalendarSelection()
        isMonthChooserOpen = false
    }

    /** Shows the month of [date], or the nearest one within the limits, and closes the list of months. */
    fun showMonth(date: UiseDate) {
        pager.requestScrollToPage(limits.pageOf(date))
        isMonthChooserOpen = false
    }

    internal fun tap(date: UiseDate) {
        selection = selection.tap(date, limits)
    }

    /** Takes new limits: the month stays, and a range is cut to them. */
    internal fun updateLimits(newLimits: UiseCalendarLimits) {
        if (newLimits == limits) return
        val month = shownMonth
        limits = newLimits
        selection = selection.within(newLimits)
        pager.requestScrollToPage(newLimits.pageOf(month))
    }

    internal companion object {
        fun saver(limits: UiseCalendarLimits) =
            listSaver<UiseCalendarState, Any?>(
                save = {
                    listOf(
                        it.tab,
                        it.shownMonth.epochDay,
                        it.selection.from?.epochDay,
                        it.selection.to?.epochDay,
                        it.selection.pending,
                        it.isMonthChooserOpen,
                    )
                },
                restore = { saved ->
                    UiseCalendarState(
                        initialLimits = limits,
                        initialTab = saved[0] as Int,
                        initialMonth = UiseDate.fromEpochDay(saved[1] as Long),
                        initialSelection =
                            UiseCalendarSelection(
                                from = (saved[2] as Long?)?.let(UiseDate::fromEpochDay),
                                to = (saved[3] as Long?)?.let(UiseDate::fromEpochDay),
                                pending = saved[4] as Boolean,
                            ),
                        initialChooserOpen = saved[5] as Boolean,
                    )
                },
            )
    }
}

/**
 * The state of a [UiseCalendar], kept over configuration changes.
 *
 * @param maxDate the last day that can be picked.
 * @param minDate the first one; null lets the calendar go back a hundred years.
 * @param initialMonth any day of the month to show first.
 * @param initialTab the index of the tab to open.
 */
@Composable
fun rememberUiseCalendarState(
    maxDate: UiseDate,
    minDate: UiseDate? = null,
    initialMonth: UiseDate = maxDate,
    initialTab: Int = 0,
): UiseCalendarState {
    val limits = UiseCalendarLimits(minDate, maxDate)
    val state =
        rememberSaveable(saver = UiseCalendarState.saver(limits)) {
            UiseCalendarState(limits, initialTab, initialMonth)
        }
    SideEffect { state.updateLimits(limits) }
    return state
}

/**
 * A calendar that picks one day or a range of days, with a tab for each way the caller offers: the content of
 * [UiseCalendarSheet], for other holders.
 *
 * In a range the first tap is already a range of one day, the second ends it and, on the same day, cancels it. Only the
 * confirm button reports a range.
 *
 * @param tabs the tabs, at least one. With one tab its title is shown as a heading.
 * @param onDayPicked a day was tapped on a [UiseCalendarMode.Day] tab.
 * @param onRangeConfirmed the confirm button of a [UiseCalendarMode.Range] tab; both days are included, `from <= to`.
 * @param onClose adds a close button.
 * @param today the day marked as today.
 * @param locale for the names, the digits and the first day of the week.
 */
@Composable
fun UiseCalendar(
    state: UiseCalendarState,
    tabs: List<UiseCalendarTab>,
    onDayPicked: (UiseDate) -> Unit,
    onRangeConfirmed: (from: UiseDate, to: UiseDate) -> Unit,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
    today: UiseDate = UiseDate.today(),
    locale: Locale = UiseCalendarDefaults.locale(),
) {
    require(tabs.isNotEmpty()) { "a calendar needs a tab" }
    val spacing = UiseTheme.spacing
    val names = remember(locale) { UiseCalendarLocale(locale) }
    val tabIndex = state.tab.coerceIn(tabs.indices)
    val tab = tabs[tabIndex]
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val weekdayHeight = UiseCalendarDefaults.WeekdayRowHeight * fontScale
    val daysHeight = weekdayHeight + UiseCalendarDefaults.CellSize * CALENDAR_ROWS

    // Scrolls where the screen is too low for it all, as a phone held sideways.
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CalendarHead(tabs, tabIndex, state::selectTab, onClose)
        MonthRow(state, names)
        if (state.isMonthChooserOpen) {
            UiseCalendarMonthChooser(state, names, Modifier.fillMaxWidth().height(daysHeight))
        } else {
            UiseCalendarDays(
                state = state,
                names = names,
                mode = tab.mode,
                today = today,
                weekdayHeight = weekdayHeight,
                onDayClick = { date ->
                    if (tab.mode == UiseCalendarMode.Day) onDayPicked(date) else state.tap(date)
                },
                modifier = Modifier.height(daysHeight),
            )
        }
        // Where some tab picks a range, its place is kept on the others, so that the tabs have the same height.
        if (tabs.any { it.mode == UiseCalendarMode.Range }) {
            RangeFooter(state, names, tab, onRangeConfirmed)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarHead(
    tabs: List<UiseCalendarTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onClose: (() -> Unit)?,
) {
    val spacing = UiseTheme.spacing
    val colors = UiseTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = spacing.md, end = spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (tabs.size > 1) {
            SecondaryTabRow(
                selectedTabIndex = selected,
                modifier = Modifier.weight(1f),
                containerColor = Color.Transparent,
            ) {
                tabs.forEachIndexed { index, tab ->
                    Tab(
                        selected = index == selected,
                        onClick = { onSelect(index) },
                        text = { Text(tab.title, textAlign = TextAlign.Center) },
                        selectedContentColor = colors.primary,
                        unselectedContentColor = colors.onSurfaceVariant,
                    )
                }
            }
        } else {
            Text(
                text = tabs[0].title,
                style = UiseTheme.typography.material.titleMedium,
                color = colors.onSurface,
                modifier = Modifier.weight(1f).padding(start = spacing.sm).semantics { heading() },
            )
        }
        if (onClose != null) {
            IconButton(onClick = onClose) {
                UiseIcon(
                    R.drawable.uise_ic_x,
                    contentDescription = stringResource(R.string.uise_calendar_close),
                    tint = colors.onSurfaceVariant,
                )
            }
        }
    }
}

/** The month and year, which opens the list of them, and the arrows to the months around. */
@Composable
private fun MonthRow(
    state: UiseCalendarState,
    names: UiseCalendarLocale,
) {
    val spacing = UiseTheme.spacing
    val colors = UiseTheme.colors
    val motion = UiseTheme.motion
    val scope = rememberCoroutineScope()
    val open = state.isMonthChooserOpen

    fun move(months: Int) {
        // From where the pager is heading, so that quick taps add up.
        val page = state.pager.targetPage + months
        scope.launch {
            if (motion.enabled) {
                state.pager.animateScrollToPage(page, animationSpec = motion.medium())
            } else {
                state.pager.scrollToPage(page)
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            Row(
                modifier =
                    Modifier
                        .heightIn(min = UiseCalendarDefaults.CellSize)
                        .clickable(
                            onClickLabel =
                                stringResource(
                                    if (open) R.string.uise_calendar_show_days else R.string.uise_calendar_choose_month,
                                ),
                            role = Role.Button,
                        ) { state.isMonthChooserOpen = !open }
                        .padding(horizontal = spacing.md),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = names.monthTitle(state.shownMonth),
                    // The title is in the language of the locale, whatever the direction of the layout.
                    style = UiseTheme.typography.material.titleSmall.directedByContent(),
                    color = colors.onSurface,
                )
                UiseIcon(
                    if (open) R.drawable.uise_ic_chevron_up else R.drawable.uise_ic_chevron_down,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                )
            }
        }
        MonthArrow(
            icon = R.drawable.uise_ic_chevron_left,
            description = stringResource(R.string.uise_calendar_previous_month),
            enabled = !open && state.pager.targetPage > 0,
            onClick = { move(-1) },
        )
        MonthArrow(
            icon = R.drawable.uise_ic_chevron_right,
            description = stringResource(R.string.uise_calendar_next_month),
            enabled = !open && state.pager.targetPage < state.limits.monthCount - 1,
            onClick = { move(1) },
        )
    }
}

@Composable
private fun MonthArrow(
    icon: Int,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, enabled = enabled) {
        UiseIcon(
            icon,
            contentDescription = description,
            tint = UiseTheme.colors.onSurfaceVariant.copy(alpha = if (enabled) 1f else UiseListRowDefaults.DisabledAlpha),
        )
    }
}

/** The picked days, a tap on one of which shows its month, and the confirm button. */
@Composable
private fun RangeFooter(
    state: UiseCalendarState,
    names: UiseCalendarLocale,
    tab: UiseCalendarTab,
    onRangeConfirmed: (from: UiseDate, to: UiseDate) -> Unit,
) {
    val spacing = UiseTheme.spacing
    val colors = UiseTheme.colors
    val shown = tab.mode == UiseCalendarMode.Range
    val from = state.selection.from
    val to = state.selection.to ?: from
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg)
                .then(if (shown) Modifier else Modifier.alpha(0f).clearAndSetSemantics {}),
    ) {
        Row(
            modifier =
                Modifier
                    .heightIn(min = UiseCalendarDefaults.CellSize)
                    .semantics(mergeDescendants = false) { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (from == null || to == null) {
                Text(
                    text = stringResource(R.string.uise_calendar_select_days),
                    style = UiseTheme.typography.material.titleSmall,
                    color = colors.onSurfaceVariant,
                )
            } else {
                if (from != to) {
                    SummaryDate(names.shortDate(from, withYear = from.year != to.year)) { state.showMonth(from) }
                    Text("–", color = colors.onSurfaceVariant)
                }
                SummaryDate(names.shortDate(to, withYear = true)) { state.showMonth(to) }
            }
        }
        Spacer(Modifier.height(spacing.xs))
        Button(
            onClick = { if (from != null && to != null) onRangeConfirmed(from, to) },
            enabled = shown && from != null,
            modifier =
                Modifier
                    .widthIn(max = UiseCalendarDefaults.CellSize * CALENDAR_COLUMNS)
                    .fillMaxWidth()
                    .heightIn(min = UiseCalendarDefaults.CellSize)
                    .align(Alignment.CenterHorizontally),
        ) {
            Text(tab.confirmText ?: stringResource(android.R.string.ok))
        }
    }
}

@Composable
private fun SummaryDate(
    text: String,
    onClick: () -> Unit,
) {
    TextButton(onClick = onClick) {
        Text(text, style = UiseTheme.typography.material.titleSmall.directedByContent())
    }
}
