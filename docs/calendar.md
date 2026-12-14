# Calendar

A calendar that picks **one day** or **a range of days**. It is shown in a bottom sheet, with a tab for each way of
picking that the app offers. It gives the app calendar days with no time and no time zone.

```kotlin
var open by rememberSaveable { mutableStateOf(false) }
if (open) {
    val today = UiseDate.today()
    UiseCalendarSheet(
        tabs = listOf(
            UiseCalendarTab(UiseCalendarMode.Day, "Go to date"),
            UiseCalendarTab(UiseCalendarMode.Range, "Clear history", confirmText = "Clear history"),
        ),
        maxDate = today,
        initialMonth = tappedDay,
        onDayPicked = { day -> open = false; goTo(day) },
        onRangeConfirmed = { from, to -> open = false; askBeforeClearing(from, to) },
        onDismiss = { open = false },
    )
}
```

## Pieces

| | |
|---|---|
| `UiseDate` | A Gregorian day: `year`, `month` (1-12), `day`. It is comparable, and has `epochDay`, `plusDays` and `plusMonths`. `UiseDate.today()` gives today on the device. On Android 8 and later, `toLocalDate()` and `LocalDate.toUiseDate()` convert it. |
| `UiseCalendarTab` | The mode (`Day` or `Range`), the tab's title, and the label of the confirm button of a range (default: the system's "OK"). |
| `UiseCalendarSheet` | The calendar in a `ModalBottomSheet`. It is fully open or closed, with no half state. |
| `UiseCalendar` | The content of the sheet, for another holder. Its state comes from `rememberUiseCalendarState(maxDate, minDate, initialMonth, initialTab)`. |

The sheet never closes itself. The app removes it in each of the three callbacks.

## How picking works

- **The tabs.** The app names the tabs, decides which ones are offered, and gives the one that opens first. With one
  tab, its title is a heading and there is no tab row. **Switching tabs drops the selection.** If any tab picks a
  range, the room of its footer is kept on the other tabs too, so the sheet keeps its height.
- **One day:** a tap on a day calls `onDayPicked`.
- **A range:**
  - The first tap is already a range of that one day, and the confirm button is enabled.
  - A second tap ends the range, in either order: the days are put in order.
  - A second tap on the **same** day cancels the selection, and the button is disabled again.
  - The tap after a finished range starts a new one.
  - Only the confirm button reports the range, as `onRangeConfirmed(from, to)`. Both days are included, and
    `from <= to`; a one-day range has `from == to`.
- **What picks nothing.** The close button, the back button, a tap outside the sheet and a swipe down only call
  `onDismiss`. None of them ever reports a range.
- **The summary** above the confirm button shows the range picked. A tap on one of its dates shows that date's month.

## Limits and moving

- `maxDate` is the last day that can be picked; for a chat that is today. `minDate` is the first one. Without it, the
  calendar goes back 100 years.
- Days outside the limits are shown, but greyed and disabled. Days of the months before and after are not shown. A
  month always has six rows, so the height does not change.
- **Month by month:** with the arrows, or by swiping. The arrows stop at the months of the limits.
- **Far:** a tap on the month title opens a list of the years within the limits, each with its twelve months. The list
  opens at the month shown, and one tap shows that month. Months outside the limits are disabled. Four months fit a
  row, or three or two where the names are long.
- `initialMonth` is any day of the month shown first. A day outside the limits shows the nearest month.
- When the limits change while the calendar is shown, the month stays and the range is cut to them.

## Locale

The month and weekday names, the digits and the first day of the week come from the locale. By default that is the
app's first locale (`UiseCalendarDefaults.locale()`). On Android 14 and later it includes the first day of the week the
user chose in the regional preferences. The names come from ICU, which is on the device from Android 7.

- The month title is in its standalone form, such as "Декабрь 2026 г." in Russian, not the "декабря" of a date.
- Weekday names are the short ones. Where one is wider than its column, all of them become the narrow ones.
- The days are always Gregorian, also in a locale with another calendar, such as Thai or Persian, because that is what
  `UiseDate` counts.
- Pass `locale` to override it, as the gallery and the tests do.

## What the caller turns the days into

The calendar gives days. Turning a day into an instant is the caller's work:

- **Going to a day:** that day's local midnight, `toLocalDate().atStartOfDay(zone)`.
- **A range of days:** from the local midnight of `from` to the instant before the local midnight after `to`. This is
  right across a daylight saving change, where "+24 hours" is not.
- **A range that ends today** usually means "up to now" and should be sent with an open end, as messages written
  later today belong to it too.

## Accessibility

- Every day is a 48 dp target, with the whole date as its name, such as "Wednesday, December 9, 2026". Today is
  announced as "Today, …".
- Days in a range report themselves as selected. Days outside the limits are disabled.
- The column heads are not read, since every day says its weekday.
- The summary is a polite live region, so the picked range is announced.
- The arrows, the close button and the month title have spoken names.

## Why a grid of its own

Material 3 has `DatePicker` and `DateRangePicker`, but they do not give what is described above:

- `DateRangePicker` stacks the months in a vertical list. It cannot move month by month or jump to a month.
- After the first tap of `DateRangePicker`, a tap on an earlier day restarts the range, where this calendar orders the
  two days. Its first tap is not yet a range.
- The two pickers have different layouts, so one sheet with tabs would change its height and look on each switch.
- Both work with UTC milliseconds, and their year picker chooses only a year.

The grid is therefore its own, built from Material 3 parts: `ModalBottomSheet`, `SecondaryTabRow`, `HorizontalPager`,
`IconButton`, `Button` and `FilterChip`. All colours, type, shapes, spacing and motion come from the uise tokens.

## Differences from uise-desktop

The rules of picking follow `Calendar` and `CalendarDialog` of uise-desktop. These are the differences:

- Only the single day and the range are offered, not the multiple or extended selections, nor dragging across days.
- The days of the months before and after are not shown, where the desktop greys them.
- The desktop's month wheel with OK and Cancel becomes the list of years with their months.
- The sheet does not close itself after a time without use.
- No weekend colours.
