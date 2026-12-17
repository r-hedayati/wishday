package app.birthdaycalendar.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import app.birthdaycalendar.friend.matchesSearch
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.birthdaycalendar.birthday.UpcomingBirthday
import app.birthdaycalendar.birthday.persian
import app.birthdaycalendar.birthday.toShamsi
import app.birthdaycalendar.birthday.upcoming
import app.birthdaycalendar.friend.Friend
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun UpcomingScreen(
    friends: List<Friend>,
    photoFile: (Friend) -> File?,
    onOpenFriend: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onAddFriend: () -> Unit,
    shamsi: Boolean,
    bottomBar: @Composable () -> Unit,
) {
    val today = LocalDate.now()
    val all = remember(friends, today) { upcoming(friends, today) }
    // null while not searching; while searching, the big "next up" card steps aside for plain results.
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    val searching = query != null
    val list = remember(all, query) { all.filter { matchesSearch(it.friend.name, query.orEmpty()) } }
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    BackHandler(enabled = searching) { query = null }

    Scaffold(
        modifier = if (searching) Modifier else Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            if (searching) {
                SearchBar(query.orEmpty(), onQuery = { query = it }, onClose = { query = null })
            } else {
                LargeTopAppBar(
                    title = { Text("Birthdays") },
                    actions = {
                        if (all.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Search, contentDescription = "Search") }
                        }
                        IconButton(onClick = onOpenSettings) { Icon(Icons.Outlined.Settings, contentDescription = "Settings") }
                    },
                    scrollBehavior = scroll,
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddFriend) { Icon(Icons.Filled.Add, contentDescription = "Add Friend") }
        },
        bottomBar = bottomBar,
    ) { inner ->
        if (list.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(inner).padding(40.dp), contentAlignment = Alignment.Center) {
                Text(
                    if (searching) "No Friends match “${query.orEmpty().trim()}”."
                    else "Add your first Friend with +, sync with Facebook, or import a Backup File from Settings.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.consumeWindowInsets(inner),
            contentPadding = PaddingValues(top = inner.calculateTopPadding(), bottom = inner.calculateBottomPadding() + 96.dp),
        ) {
            // Everyone sharing the nearest birthday date goes in the big card together.
            val next = if (searching) emptyList() else list.takeWhile { it.date == list.first().date }
            if (next.isNotEmpty()) item(key = "next") { NextUp(next, photoFile, shamsi, onOpenFriend) }
            list.drop(next.size).groupBy { YearMonth.from(it.date) }.forEach { (month, items) ->
                stickyHeader(key = "month-$month") { MonthHeader(month, YearMonth.from(today)) }
                items(items, key = { it.friend.id }) { item ->
                    UpcomingRow(item, photoFile(item.friend), shamsi) { onOpenFriend(item.friend.id) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchBar(query: String, onQuery: (String) -> Unit, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close search") }
        },
        title = {
            TextField(
                value = query,
                onValueChange = onQuery,
                placeholder = { Text("Search Friends") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        },
        actions = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQuery("") }) { Icon(Icons.Filled.Close, contentDescription = "Clear") }
            }
        },
    )
}

private val LONG_DATE = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH)
private val SHORT_DATE = DateTimeFormatter.ofPattern("EEE d", Locale.ENGLISH)

/** The one loud element: who's next, and how long until then. Several people share it if they share the day. */
@Composable
private fun NextUp(group: List<UpcomingBirthday>, photoFile: (Friend) -> File?, shamsi: Boolean, onOpen: (Long) -> Unit) {
    val first = group.first()
    val isToday = first.daysUntil == 0L
    Card(
        onClick = { if (group.size == 1) onOpen(first.friend.id) },
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = if (isToday) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
        ),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    when (first.daysUntil) {
                        0L -> Text("Today", style = MaterialTheme.typography.displayMedium)
                        1L -> Text("Tomorrow", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                        else -> Row(verticalAlignment = Alignment.Bottom) {
                            Text("${first.daysUntil}", style = MaterialTheme.typography.displayLarge)
                            Text(
                                "days to go",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(start = 8.dp, bottom = 12.dp),
                            )
                        }
                    }
                    Text(first.date.format(LONG_DATE), style = MaterialTheme.typography.bodyLarge)
                    if (shamsi) Text(first.date.toShamsi().persian(), style = MaterialTheme.typography.bodyLarge)
                    if (group.size > 1) {
                        Text("${group.size} birthdays", style = MaterialTheme.typography.titleMedium)
                    }
                }
                if (group.size == 1) {
                    Spacer(Modifier.width(16.dp))
                    FriendAvatar(first.friend.name, photoFile(first.friend), size = 104.dp)
                }
            }
            if (group.size == 1) {
                Spacer(Modifier.size(12.dp))
                Text(first.friend.name, style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                first.ageTurning?.let { Text("Turns $it", style = MaterialTheme.typography.bodyLarge) }
            } else {
                Spacer(Modifier.size(8.dp))
                group.forEach { item ->
                    Row(
                        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).clickable { onOpen(item.friend.id) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        FriendAvatar(item.friend.name, photoFile(item.friend), size = 64.dp)
                        Column(Modifier.weight(1f)) {
                            Text(item.friend.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            item.ageTurning?.let { Text("Turns $it", style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthHeader(month: YearMonth, current: YearMonth) {
    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Text(
            month.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH) + if (month.year != current.year) " ${month.year}" else "",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 8.dp),
        )
    }
}

@Composable
private fun UpcomingRow(item: UpcomingBirthday, photo: File?, shamsi: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        FriendAvatar(item.friend.name, photo, size = 52.dp)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.friend.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (item.friend.closeFriend) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = "Close Friend",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(start = 6.dp).size(16.dp),
                    )
                }
                if (item.friend.reminderOn) {
                    Icon(
                        Icons.Outlined.Notifications,
                        contentDescription = "Reminder on",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp).size(16.dp),
                    )
                }
            }
            item.ageTurning?.let {
                Text(
                    "Turns $it",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(item.date.format(SHORT_DATE), style = MaterialTheme.typography.titleMedium)
            if (shamsi) {
                Text(
                    item.date.toShamsi().persian(withYear = false),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Countdown(item.daysUntil)
        }
    }
}

@Composable
private fun Countdown(daysUntil: Long) {
    if (daysUntil <= 1) {
        Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = CircleShape) {
            Text(
                if (daysUntil == 0L) "Today" else "Tomorrow",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
            )
        }
    } else {
        Text(
            "in $daysUntil days",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
