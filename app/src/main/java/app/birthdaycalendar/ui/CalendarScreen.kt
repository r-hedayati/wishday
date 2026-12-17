package app.birthdaycalendar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.birthdaycalendar.birthday.ShamsiDate
import app.birthdaycalendar.birthday.birthdaysBetween
import app.birthdaycalendar.birthday.persianWithWeekday
import app.birthdaycalendar.birthday.rtl
import app.birthdaycalendar.birthday.shamsiMonthTitle
import app.birthdaycalendar.birthday.persianDigits
import app.birthdaycalendar.birthday.shamsiMonthLength
import app.birthdaycalendar.birthday.toLocalDate
import app.birthdaycalendar.birthday.toShamsi
import app.birthdaycalendar.settings.CalendarSystem
import app.birthdaycalendar.friend.Friend
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale
import kotlinx.coroutines.launch

/** Pages either side of this month: about 100 years each way. */
private const val CENTER = 1200

/** One page of the calendar: a Gregorian or a Shamsi month. */
private class MonthView(val first: LocalDate, val length: Int, val title: String, val shamsi: Boolean) {
    val last: LocalDate get() = first.plusDays(length - 1L)
    operator fun contains(date: LocalDate) = !date.isBefore(first) && !date.isAfter(last)
}

private fun monthView(system: CalendarSystem, today: LocalDate, offset: Int): MonthView =
    if (system == CalendarSystem.SHAMSI) {
        val now = today.toShamsi()
        val index = now.year * 12 + (now.month - 1) + offset
        val year = Math.floorDiv(index, 12)
        val month = Math.floorMod(index, 12) + 1
        MonthView(
            ShamsiDate(year, month, 1).toLocalDate(),
            shamsiMonthLength(year, month),
            shamsiMonthTitle(year, month),
            shamsi = true,
        )
    } else {
        val month = YearMonth.from(today).plusMonths(offset.toLong())
        MonthView(
            month.atDay(1),
            month.lengthOfMonth(),
            month.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH) + if (month.year != today.year) " ${month.year}" else "",
            shamsi = false,
        )
    }

/** Month grid with Friend Photos on their birthdays. Swipe left or right to change month. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    friends: List<Friend>,
    photoFile: (Friend) -> File?,
    calendar: CalendarSystem,
    onCalendarChange: (CalendarSystem) -> Unit,
    onOpenFriend: (Long) -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    val today = LocalDate.now()
    val pager = key(calendar) { rememberPagerState(initialPage = CENTER) { CENTER * 2 + 1 } }
    val scope = rememberCoroutineScope()
    fun monthAt(page: Int) = monthView(calendar, today, page - CENTER)
    fun defaultDay(month: MonthView): LocalDate = if (today in month) today else month.first

    var selected by rememberSaveable { mutableStateOf(today) }
    val shown = monthAt(pager.currentPage)
    LaunchedEffect(pager, pager.settledPage) {
        val month = monthAt(pager.settledPage)
        if (selected !in month) selected = defaultDay(month)
    }

    val shamsi = calendar == CalendarSystem.SHAMSI
    val appDirection = LocalLayoutDirection.current
    // In Shamsi mode the whole calendar is Persian and right to left; the app's bottom bar is not.
    CompositionLocalProvider(LocalLayoutDirection provides if (shamsi) LayoutDirection.Rtl else appDirection) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(shown.title) },
                actions = {
                    TextButton(onClick = {
                        onCalendarChange(if (calendar == CalendarSystem.SHAMSI) CalendarSystem.GREGORIAN else CalendarSystem.SHAMSI)
                    }) { Text(if (shamsi) "میلادی" else "شمسی") }
                    if (pager.currentPage != CENTER) {
                        TextButton(onClick = { scope.launch { pager.animateScrollToPage(CENTER) } }) {
                            Text(if (shamsi) "امروز" else "Today")
                        }
                    }
                    // Previous on the left, next on the right in both calendars, matching the swipe.
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row {
                            IconButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = if (shamsi) "ماه قبل" else "Previous month",
                                )
                            }
                            IconButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = if (shamsi) "ماه بعد" else "Next month",
                                )
                            }
                        }
                    }
                },
            )
        },
        bottomBar = { CompositionLocalProvider(LocalLayoutDirection provides appDirection) { bottomBar() } },
    ) { inner ->
        // Swiping works the same in both calendars (swipe left for the next month), so the pager itself
        // is always left to right; each Shamsi page inside it is still right to left.
        val pageDirection = LocalLayoutDirection.current
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        HorizontalPager(state = pager, modifier = Modifier.padding(inner).fillMaxSize()) { page ->
            val month = monthAt(page)
            CompositionLocalProvider(LocalLayoutDirection provides pageDirection) {
            MonthPage(
                month = month,
                today = today,
                selected = if (selected in month) selected else defaultDay(month),
                friends = friends,
                photoFile = photoFile,
                onSelect = { selected = it },
                onOpenFriend = onOpenFriend,
            )
            }
        }
        }
    }
    }
}

private val DAY_TITLE = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH)
private val PERSIAN_WEEKDAYS = mapOf(
    DayOfWeek.SATURDAY to "ش", DayOfWeek.SUNDAY to "ی", DayOfWeek.MONDAY to "د", DayOfWeek.TUESDAY to "س",
    DayOfWeek.WEDNESDAY to "چ", DayOfWeek.THURSDAY to "پ", DayOfWeek.FRIDAY to "ج",
)

@Composable
private fun MonthPage(
    month: MonthView,
    today: LocalDate,
    selected: LocalDate,
    friends: List<Friend>,
    photoFile: (Friend) -> File?,
    onSelect: (LocalDate) -> Unit,
    onOpenFriend: (Long) -> Unit,
) {
    val byDate = remember(friends, month.first, month.length) { birthdaysBetween(friends, month.first, month.last) }
    val firstDayOfWeek = if (month.shamsi) DayOfWeek.SATURDAY else WeekFields.of(LocalConfiguration.current.locales[0]).firstDayOfWeek
    val leadingBlanks = (month.first.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
    val cells: List<LocalDate?> = List(leadingBlanks) { null } + (0 until month.length).map { month.first.plusDays(it.toLong()) }
    val week = (0 until 7).map { DayOfWeek.of((firstDayOfWeek.value - 1 + it) % 7 + 1) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
        Column {
                Row(Modifier.fillMaxWidth()) {
                    week.forEach {
                        Text(
                            if (month.shamsi) PERSIAN_WEEKDAYS.getValue(it) else it.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                            Modifier.weight(1f).padding(vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                cells.chunked(7).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        (0 until 7).forEach { i ->
                            val date = row.getOrNull(i)
                            Box(Modifier.weight(1f).aspectRatio(0.78f).padding(2.dp)) {
                                if (date != null) {
                                    DayCell(
                                        label = if (month.shamsi) persianDigits(date.toShamsi().day) else "${date.dayOfMonth}",
                                        friends = byDate[date].orEmpty(),
                                        photoFile = photoFile,
                                        isToday = date == today,
                                        isSelected = date == selected,
                                        onClick = { onSelect(date) },
                                    )
                                }
                            }
                        }
                    }
                }
        }

        val chosen = byDate[selected].orEmpty()
        Text(
            if (month.shamsi) selected.toShamsi().persianWithWeekday() else selected.format(DAY_TITLE),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 8.dp, top = 20.dp),
        )
        Spacer(Modifier.size(8.dp))
        if (chosen.isEmpty()) {
            Text(
                if (month.shamsi) "تولدی در این روز نیست" else "No birthdays on this day",
                Modifier.padding(start = 8.dp, bottom = 24.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        chosen.forEach { f ->
            Row(
                Modifier.fillMaxWidth().clickable { onOpenFriend(f.id) }.padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                FriendAvatar(f.name, photoFile(f), size = 48.dp)
                Column {
                    Text(f.name, style = MaterialTheme.typography.titleMedium)
                    f.birthYear?.let {
                        Text(
                            if (month.shamsi) rtl("${persianDigits(selected.year - it)} ساله می‌شود") else "Turns ${selected.year - it}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    label: String,
    friends: List<Friend>,
    photoFile: (Friend) -> File?,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    Column(
        Modifier.fillMaxSize()
            .background(if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface, shape)
            .clickable(onClick = onClick)
            .padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
                Modifier.size(24.dp).background(
                    if (isToday) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                    CircleShape,
                ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isToday) FontWeight.Bold else null,
                    color = if (isToday) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface,
                )
        }
        friends.firstOrNull()?.let { first ->
            Box(Modifier.padding(top = 4.dp)) {
                FriendAvatar(first.name, photoFile(first), size = 32.dp)
                if (friends.size > 1) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                        modifier = Modifier.align(Alignment.BottomEnd).offset(x = 6.dp, y = 4.dp),
                    ) {
                        Text(
                            "+${friends.size - 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
