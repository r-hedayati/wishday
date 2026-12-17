package app.birthdaycalendar.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.birthdaycalendar.contacts.ContactsImportPlan
import app.birthdaycalendar.contacts.PhoneContact
import app.birthdaycalendar.contacts.planContactsImport
import app.birthdaycalendar.contacts.readContactPhoto
import app.birthdaycalendar.contacts.readContactThumbnail
import app.birthdaycalendar.contacts.readContacts
import app.birthdaycalendar.contacts.sameName
import app.birthdaycalendar.friend.Friend
import app.birthdaycalendar.storage.FriendStore
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * One-off, owner-confirmed Contacts Import. Contacts with a birthday are added straight away (possible
 * duplicates start unticked). Contacts without one start unticked; those the owner ticks are handed
 * back in [onDone] so the owner can type each one's Birthday.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsImportScreen(
    store: FriendStore,
    existing: List<Friend>,
    onDone: (imported: Int, needBirthday: List<PhoneContact>) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var granted by remember {
        mutableStateOf(context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED)
    }
    var plan by remember { mutableStateOf<ContactsImportPlan?>(null) }
    val chosen = remember { mutableStateListOf<Long>() }
    var importing by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }

    fun duplicateOf(c: PhoneContact) = existing.firstOrNull { sameName(it.name, c.name) }
    fun toggle(c: PhoneContact) { if (c.contactId in chosen) chosen.remove(c.contactId) else chosen.add(c.contactId) }

    LaunchedEffect(granted) {
        if (!granted) permission.launch(Manifest.permission.READ_CONTACTS)
        else {
            val p = withContext(Dispatchers.IO) { planContactsImport(readContacts(context), existing) }
            plan = p
            chosen.addAll(p.withBirthday.filter { duplicateOf(it) == null }.map { it.contactId })
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Import from Contacts") },
                navigationIcon = { TextButton(onClick = { onDone(0, emptyList()) }) { Text("Cancel") } },
            )
        },
        bottomBar = {
            val p = plan
            if (p != null && (p.withBirthday.isNotEmpty() || p.withoutBirthday.isNotEmpty())) {
                val ready = p.withBirthday.filter { it.contactId in chosen }
                val needBirthday = p.withoutBirthday.filter { it.contactId in chosen }
                Button(
                    enabled = chosen.isNotEmpty() && !importing,
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    onClick = {
                        importing = true
                        scope.launch {
                            val withPhotos = withContext(Dispatchers.IO) {
                                ready.map { c ->
                                    Friend(id = 0, name = c.name, birthday = c.birthday!!, birthYear = c.birthYear) to
                                        runCatching { readContactPhoto(context, c.contactId) }.getOrNull()
                                }
                            }
                            if (withPhotos.isNotEmpty()) store.addFromContacts(withPhotos)
                            onDone(ready.size, needBirthday)
                        }
                    },
                ) {
                    Text(
                        when {
                            needBirthday.isEmpty() -> "Import ${ready.size}"
                            ready.isEmpty() -> "Next: add ${needBirthday.size} birthdays"
                            else -> "Import ${ready.size}, then add ${needBirthday.size} birthdays"
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        val p = plan
        when {
            !granted -> Message(innerPadding, "Allow access to Contacts to choose who to add.")
            p == null -> Message(innerPadding, "Reading Contacts…")
            p.withBirthday.isEmpty() && p.withoutBirthday.isEmpty() ->
                Message(innerPadding, "Everyone in your Contacts is already in the app.")
            else -> LazyColumn(contentPadding = innerPadding) {
                if (p.withBirthday.isNotEmpty()) {
                    item(key = "with") { Header("With a birthday", "Added as they are.") }
                    items(p.withBirthday, key = { it.contactId }) { c ->
                        val duplicate = duplicateOf(c)
                        ContactRow(
                            c,
                            checked = c.contactId in chosen,
                            detail = "${Month.of(c.birthday!!.month).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)} ${c.birthday.day}" +
                                (c.birthYear?.let { ", $it" } ?: ""),
                            warning = duplicate?.let { "Possibly already a Friend: ${it.name}" },
                        ) { toggle(c) }
                    }
                }
                if (p.withoutBirthday.isNotEmpty()) {
                    item(key = "without") {
                        Header(
                            "No birthday saved (${p.withoutBirthday.size})",
                            "Tick the ones to add; you'll type each birthday next. People already in the app aren't listed.",
                        )
                    }
                    items(p.withoutBirthday, key = { it.contactId }) { c ->
                        ContactRow(c, checked = c.contactId in chosen, detail = null, warning = null) { toggle(c) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(title: String, subtitle: String) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 6.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ContactRow(c: PhoneContact, checked: Boolean, detail: String?, warning: String?, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.padding(8.dp))
        ContactAvatar(c)
        Column(Modifier.padding(start = 12.dp)) {
            Text(c.name)
            detail?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            warning?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/** The Contact's own photo, loaded when its row scrolls into view; initials if it has none. */
@Composable
private fun ContactAvatar(c: PhoneContact) {
    val context = LocalContext.current
    val photo by produceState<ImageBitmap?>(null, c.contactId) {
        value = withContext(Dispatchers.IO) {
            runCatching { readContactThumbnail(context, c.contactId) }.getOrNull()
                ?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
        }
    }
    val image = photo
    if (image != null) {
        Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(40.dp).clip(CircleShape))
    } else {
        FriendAvatar(c.name, null, size = 40.dp)
    }
}

@Composable
private fun Message(padding: PaddingValues, text: String) {
    Box(Modifier.fillMaxSize().padding(padding).padding(32.dp), contentAlignment = Alignment.Center) { Text(text) }
}
