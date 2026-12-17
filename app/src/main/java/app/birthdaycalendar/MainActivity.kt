package app.birthdaycalendar

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import app.birthdaycalendar.settings.CalendarSystem
import app.birthdaycalendar.storage.FriendStore
import app.birthdaycalendar.sync.CapturedFriend
import app.birthdaycalendar.sync.SyncReminder
import app.birthdaycalendar.sync.downloadPhotos
import app.birthdaycalendar.sync.planSync
import app.birthdaycalendar.contacts.PhoneContact
import app.birthdaycalendar.ui.BirthdayTheme
import app.birthdaycalendar.ui.CalendarScreen
import app.birthdaycalendar.ui.ChooseCloseFriendsScreen
import app.birthdaycalendar.ui.CloseFriendsScreen
import app.birthdaycalendar.ui.ContactsImportScreen
import app.birthdaycalendar.ui.MainTabs
import app.birthdaycalendar.ui.FriendEditScreen
import app.birthdaycalendar.ui.FriendScreen
import app.birthdaycalendar.ui.LocalPhotoVersion
import app.birthdaycalendar.ui.SettingsScreen
import app.birthdaycalendar.ui.SyncPreviewScreen
import app.birthdaycalendar.ui.SyncScreen
import app.birthdaycalendar.ui.Tab
import app.birthdaycalendar.ui.UpcomingScreen
import app.birthdaycalendar.widget.BirthdayWidget
import java.time.Instant
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    /** Set when the "Time for a Facebook Sync" notification is tapped. */
    private val syncRequested = mutableStateOf(false)

    /** Set when a Friend is tapped on the home-screen widget. */
    private val friendRequested = mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handle(intent)
        val store = (application as BirthdayApp).store
        setContent { BirthdayTheme { App(store, syncRequested, friendRequested) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent) {
        if (intent.getBooleanExtra(SyncReminder.EXTRA_OPEN_SYNC, false)) syncRequested.value = true
        intent.getLongExtra(BirthdayWidget.EXTRA_FRIEND_ID, 0L).takeIf { it != 0L }?.let { friendRequested.value = it }
    }
}

private enum class Screen { UPCOMING, CLOSE_FRIENDS, CHOOSE_CLOSE_FRIENDS, CALENDAR, FRIEND, EDIT_FRIEND, ADD_FRIEND, SETTINGS, CONTACTS_IMPORT, CONTACT_BIRTHDAYS, SYNC, SYNC_PREVIEW }

@Composable
private fun App(store: FriendStore, syncRequested: MutableState<Boolean>, friendRequested: MutableState<Long?>) {
    val context = LocalContext.current
    val data by store.data.collectAsState()
    var screen by rememberSaveable { mutableStateOf(Screen.UPCOMING) }
    var friendId by rememberSaveable { mutableStateOf(0L) }
    /** Where Back from a Friend returns to: the tab they were opened from. */
    var home by rememberSaveable { mutableStateOf(Screen.UPCOMING) }
    val tabs: @Composable () -> Unit = {
        MainTabs(
            selected = when (screen) {
                Screen.CALENDAR -> Tab.CALENDAR
                Screen.CLOSE_FRIENDS -> Tab.CLOSE_FRIENDS
                else -> Tab.UPCOMING
            },
            onSelect = { tab ->
                home = when (tab) {
                    Tab.UPCOMING -> Screen.UPCOMING
                    Tab.CLOSE_FRIENDS -> Screen.CLOSE_FRIENDS
                    Tab.CALENDAR -> Screen.CALENDAR
                }
                screen = home
            },
        )
    }
    var captured by remember { mutableStateOf<List<CapturedFriend>?>(null) }
    /** Contacts the owner chose to add without a saved birthday, and how many have been handled. */
    var needBirthday by remember { mutableStateOf<List<PhoneContact>>(emptyList()) }
    var birthdayStep by remember { mutableStateOf(0) }
    var applying by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(syncRequested.value) {
        if (syncRequested.value) {
            syncRequested.value = false
            screen = Screen.SYNC
        }
    }

    LaunchedEffect(friendRequested.value) {
        friendRequested.value?.let {
            friendRequested.value = null
            friendId = it
            screen = Screen.FRIEND
        }
    }

    CompositionLocalProvider(LocalPhotoVersion provides data.photoVersion) {
        when (screen) {
            Screen.UPCOMING -> UpcomingScreen(
                friends = data.friends,
                photoFile = store::photoFile,
                onOpenFriend = { friendId = it; screen = Screen.FRIEND },
                onOpenSettings = { screen = Screen.SETTINGS },
                onAddFriend = { screen = Screen.ADD_FRIEND },
                shamsi = data.settings.calendar == CalendarSystem.SHAMSI,
                bottomBar = tabs,
            )
            Screen.ADD_FRIEND -> {
                BackHandler { screen = home }
                FriendEditScreen(store, friend = null) { id ->
                    if (id != null) { friendId = id; screen = Screen.FRIEND } else screen = home
                }
            }
            Screen.EDIT_FRIEND -> {
                BackHandler { screen = Screen.FRIEND }
                val friend = data.friends.find { it.id == friendId }
                FriendEditScreen(store, friend = friend) { id -> screen = if (id != null) Screen.FRIEND else home }
            }
            Screen.CLOSE_FRIENDS -> {
                BackHandler { home = Screen.UPCOMING; screen = Screen.UPCOMING }
                CloseFriendsScreen(
                    friends = data.friends,
                    photoFile = store::photoFile,
                    onOpenFriend = { friendId = it; screen = Screen.FRIEND },
                    onChange = { scope.launch { store.updateFriend(it) } },
                    onChoose = { screen = Screen.CHOOSE_CLOSE_FRIENDS },
                    bottomBar = tabs,
                )
            }
            Screen.CHOOSE_CLOSE_FRIENDS -> {
                BackHandler { screen = Screen.CLOSE_FRIENDS }
                ChooseCloseFriendsScreen(
                    friends = data.friends,
                    photoFile = store::photoFile,
                    onSave = { ids -> scope.launch { store.setCloseFriends(ids) }; screen = Screen.CLOSE_FRIENDS },
                    onCancel = { screen = Screen.CLOSE_FRIENDS },
                )
            }
            Screen.CALENDAR -> {
                BackHandler { home = Screen.UPCOMING; screen = Screen.UPCOMING }
                CalendarScreen(
                    friends = data.friends,
                    photoFile = store::photoFile,
                    calendar = data.settings.calendar,
                    onCalendarChange = { c -> scope.launch { store.updateSettings(data.settings.copy(calendar = c)) } },
                    onOpenFriend = { friendId = it; screen = Screen.FRIEND },
                    bottomBar = tabs,
                )
            }
            Screen.FRIEND -> {
                BackHandler { screen = home }
                val friend = data.friends.find { it.id == friendId }
                if (friend == null) {
                    screen = home
                } else {
                    FriendScreen(
                        friend = friend,
                        photo = store.photoFile(friend),
                        defaultReminderTime = data.settings.defaultReminderTime,
                        shamsi = data.settings.calendar == CalendarSystem.SHAMSI,
                        onChange = { scope.launch { store.updateFriend(it) } },
                        onEdit = { screen = Screen.EDIT_FRIEND },
                        onBack = { screen = home },
                    )
                }
            }
            Screen.SETTINGS -> {
                BackHandler { screen = Screen.UPCOMING }
                SettingsScreen(
                    store = store,
                    data = data,
                    onSyncNow = { screen = Screen.SYNC },
                    onImportContacts = { screen = Screen.CONTACTS_IMPORT },
                    onBack = { screen = Screen.UPCOMING },
                )
            }
            Screen.CONTACTS_IMPORT -> {
                BackHandler { screen = Screen.SETTINGS }
                ContactsImportScreen(store, data.friends) { imported, withoutBirthday ->
                    needBirthday = withoutBirthday
                    birthdayStep = 0
                    screen = when {
                        withoutBirthday.isNotEmpty() -> Screen.CONTACT_BIRTHDAYS
                        imported > 0 -> Screen.UPCOMING
                        else -> Screen.SETTINGS
                    }
                }
            }
            Screen.CONTACT_BIRTHDAYS -> {
                val contact = needBirthday.getOrNull(birthdayStep)
                fun finish() { needBirthday = emptyList(); home = Screen.UPCOMING; screen = Screen.UPCOMING }
                BackHandler { finish() }
                if (contact == null) {
                    finish()
                } else {
                    key(contact.contactId) {
                        FriendEditScreen(
                            store,
                            friend = null,
                            fromContact = contact,
                            step = "${birthdayStep + 1} of ${needBirthday.size}",
                        ) { birthdayStep++ }
                    }
                }
            }
            Screen.SYNC -> {
                BackHandler { screen = Screen.UPCOMING }
                SyncScreen(
                    onFinished = { captured = it; screen = Screen.SYNC_PREVIEW },
                    onCancel = { screen = Screen.UPCOMING },
                )
            }
            Screen.SYNC_PREVIEW -> {
                val found = captured.orEmpty()
                val preview = remember(found) { planSync(data.friends, found) }
                fun close() { captured = null; screen = Screen.UPCOMING }
                BackHandler(enabled = applying == null) { close() }
                SyncPreviewScreen(
                    preview = preview,
                    foundCount = found.size,
                    applying = applying,
                    onApply = {
                        scope.launch {
                            applying = "Saving photos…"
                            val urls = found.mapNotNull { c -> c.photoUrl?.let { c.facebookId to it } }.toMap()
                            val photos = downloadPhotos(urls) { done, total -> applying = "Saving photos $done of $total…" }
                            store.applySync(preview.friendsAfterApply, photos, Instant.now())
                            SyncReminder.dismiss(context)
                            applying = null
                            close()
                        }
                    },
                    onDiscard = ::close,
                )
            }
        }
    }
}
