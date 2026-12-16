package app.birthdaycalendar.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.birthdaycalendar.contacts.ContactBirthday
import app.birthdaycalendar.contacts.readContactBirthdays
import app.birthdaycalendar.contacts.readContactPhoto
import app.birthdaycalendar.contacts.sameName
import app.birthdaycalendar.friend.Friend
import app.birthdaycalendar.storage.FriendStore
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One-off, owner-confirmed Contacts Import. Possible duplicates start unticked. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsImportScreen(store: FriendStore, existing: List<Friend>, onDone: (imported: Int) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var granted by remember {
        mutableStateOf(context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED)
    }
    var contacts by remember { mutableStateOf<List<ContactBirthday>?>(null) }
    val chosen = remember { mutableStateListOf<Long>() }
    var importing by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }

    fun duplicateOf(c: ContactBirthday) = existing.firstOrNull { sameName(it.name, c.name) }

    LaunchedEffect(granted) {
        if (!granted) permission.launch(Manifest.permission.READ_CONTACTS)
        else {
            val list = withContext(Dispatchers.IO) { readContactBirthdays(context) }
            contacts = list
            chosen.addAll(list.filter { duplicateOf(it) == null }.map { it.contactId })
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Import from Contacts") },
                navigationIcon = { TextButton(onClick = { onDone(0) }) { Text("Cancel") } },
            )
        },
        bottomBar = {
            val list = contacts
            if (list != null && list.isNotEmpty()) {
                Button(
                    enabled = chosen.isNotEmpty() && !importing,
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    onClick = {
                        importing = true
                        scope.launch {
                            val picked = list.filter { it.contactId in chosen }
                            val withPhotos = withContext(Dispatchers.IO) {
                                picked.map { c ->
                                    Friend(id = 0, name = c.name, birthday = c.birthday, birthYear = c.birthYear) to
                                        runCatching { readContactPhoto(context, c.contactId) }.getOrNull()
                                }
                            }
                            store.addFromContacts(withPhotos)
                            onDone(picked.size)
                        }
                    },
                ) { Text(if (importing) "Importing…" else "Import ${chosen.size} as Friends") }
            }
        },
    ) { innerPadding ->
        val list = contacts
        when {
            !granted -> Message(innerPadding, "Allow access to Contacts to see which of them have birthdays.")
            list == null -> Message(innerPadding, "Reading Contacts…")
            list.isEmpty() -> Message(innerPadding, "None of your Contacts has a birthday saved.")
            else -> LazyColumn(contentPadding = innerPadding) {
                items(list, key = { it.contactId }) { c ->
                    val duplicate = duplicateOf(c)
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable { if (c.contactId in chosen) chosen.remove(c.contactId) else chosen.add(c.contactId) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = c.contactId in chosen, onCheckedChange = null, modifier = Modifier.padding(8.dp))
                        Column {
                            Text(c.name)
                            Text(
                                "${Month.of(c.birthday.month).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)} ${c.birthday.day}" +
                                    (c.birthYear?.let { ", $it" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            duplicate?.let {
                                Text(
                                    "Possibly already a Friend: ${it.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Message(padding: androidx.compose.foundation.layout.PaddingValues, text: String) {
    Box(Modifier.fillMaxSize().padding(padding).padding(32.dp), contentAlignment = Alignment.Center) { Text(text) }
}
