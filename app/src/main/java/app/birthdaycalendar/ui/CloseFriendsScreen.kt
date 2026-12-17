package app.birthdaycalendar.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.birthdaycalendar.birthday.UpcomingBirthday
import app.birthdaycalendar.birthday.upcoming
import app.birthdaycalendar.friend.Friend
import app.birthdaycalendar.friend.matchesSearch
import app.birthdaycalendar.reminders.WEEK_AHEAD_DAYS
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

private val DATE = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)

/**
 * The Close Friends in one place, soonest first. Anyone whose birthday is within a week (their
 * Week-ahead Reminder has fired) is in "This week", where their Gift Ideas matter most.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloseFriendsScreen(
    friends: List<Friend>,
    photoFile: (Friend) -> File?,
    onOpenFriend: (Long) -> Unit,
    onChange: (Friend) -> Unit,
    onChoose: () -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    val today = LocalDate.now()
    val close = remember(friends, today) { upcoming(friends.filter { it.closeFriend }, today) }
    val (thisWeek, later) = close.partition { it.daysUntil <= WEEK_AHEAD_DAYS }
    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    fun unstar(friend: Friend) {
        onChange(friend.copy(closeFriend = false))
        scope.launch {
            val result = snackbar.showSnackbar("${friend.name.substringBefore(' ')} is no longer a Close Friend", "Undo")
            if (result == SnackbarResult.ActionPerformed) onChange(friend)
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("Close Friends") },
                actions = {
                    if (close.isNotEmpty()) {
                        IconButton(onClick = onChoose) { Icon(Icons.Outlined.Edit, contentDescription = "Choose Close Friends") }
                    }
                },
                scrollBehavior = scroll,
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = bottomBar,
    ) { inner ->
        if (close.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(inner).padding(40.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(48.dp))
                Text(
                    "Star the people you never want to miss. Each one gets a reminder a week before their birthday, with your gift ideas.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 20.dp),
                )
                Button(onClick = onChoose) { Text("Choose Close Friends") }
            }
            return@Scaffold
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = inner.calculateTopPadding(), bottom = inner.calculateBottomPadding() + 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (thisWeek.isNotEmpty()) {
                item(key = "this-week") { SectionTitle("This week") }
                items(thisWeek, key = { it.friend.id }) { item ->
                    CloseFriendCard(item, photoFile(item.friend), soon = true, onOpenFriend, { editing = item.friend.id }, { unstar(item.friend) })
                }
            }
            if (later.isNotEmpty()) {
                item(key = "later") { SectionTitle(if (thisWeek.isEmpty()) "Coming up" else "Later") }
                items(later, key = { it.friend.id }) { item ->
                    CloseFriendCard(item, photoFile(item.friend), soon = false, onOpenFriend, { editing = item.friend.id }, { unstar(item.friend) })
                }
            }
        }
    }

    editing?.let { id ->
        friends.find { it.id == id }?.let { friend ->
            GiftIdeasDialog(
                firstName = friend.name.substringBefore(' '),
                initial = friend.giftIdeas,
                onSave = { onChange(friend.copy(giftIdeas = it.trim())); editing = null },
                onDismiss = { editing = null },
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 12.dp),
    )
}

@Composable
private fun CloseFriendCard(
    item: UpcomingBirthday,
    photo: File?,
    soon: Boolean,
    onOpen: (Long) -> Unit,
    onEditIdeas: () -> Unit,
    onUnstar: () -> Unit,
) {
    val friend = item.friend
    Card(
        onClick = { onOpen(friend.id) },
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = if (soon) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                FriendAvatar(friend.name, photo, size = 56.dp)
                Column(Modifier.weight(1f)) {
                    Text(friend.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(
                            item.date.format(DATE),
                            when (item.daysUntil) { 0L -> "today"; 1L -> "tomorrow"; else -> "in ${item.daysUntil} days" },
                            item.ageTurning?.let { "turns $it" },
                        ).joinToString(", "),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                IconButton(onClick = onUnstar) {
                    Icon(Icons.Filled.Star, contentDescription = "Remove from Close Friends", tint = MaterialTheme.colorScheme.tertiary)
                }
            }
            Row(Modifier.padding(end = 8.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text("Gift ideas", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(
                        friend.giftIdeas.ifBlank { if (soon) "Nothing yet, and it's this week" else "Nothing yet" },
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (friend.giftIdeas.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    )
                }
                TextButton(onClick = onEditIdeas) { Text(if (friend.giftIdeas.isBlank()) "Add" else "Edit") }
            }
            if (!soon) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Notifications, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "Week-ahead reminder ${item.date.minusDays(WEEK_AHEAD_DAYS).format(DATE)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Pick Close Friends from everyone, with search. Nothing changes until Save. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChooseCloseFriendsScreen(
    friends: List<Friend>,
    photoFile: (Friend) -> File?,
    onSave: (Set<Long>) -> Unit,
    onCancel: () -> Unit,
) {
    var chosen by rememberSaveable { mutableStateOf(friends.filter { it.closeFriend }.map { it.id }.toSet()) }
    var query by rememberSaveable { mutableStateOf("") }
    val askForNotifications = rememberAskForNotifications()
    val sorted = remember(friends) { friends.sortedBy { it.name.lowercase() } }
    val shown = remember(sorted, query) { sorted.filter { matchesSearch(it.name, query) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (chosen.isEmpty()) "Choose Close Friends" else "${chosen.size} chosen") },
                navigationIcon = {
                    IconButton(onClick = onCancel) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Cancel") }
                },
                actions = {
                    TextButton(onClick = {
                        if (chosen.isNotEmpty()) askForNotifications()
                        onSave(chosen)
                    }) { Text("Save") }
                },
            )
        },
    ) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search Friends") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            if (shown.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(40.dp), contentAlignment = Alignment.Center) {
                    Text("No Friends match “${query.trim()}”.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                items(shown, key = { it.id }) { friend ->
                    val on = friend.id in chosen
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable { chosen = if (on) chosen - friend.id else chosen + friend.id }
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        FriendAvatar(friend.name, photoFile(friend), size = 44.dp)
                        Text(friend.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Checkbox(checked = on, onCheckedChange = null)
                    }
                }
            }
        }
    }
}
