package app.birthdaycalendar.ui

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.birthdaycalendar.birthday.Birthday
import app.birthdaycalendar.contacts.PhoneContact
import app.birthdaycalendar.contacts.readContactPhoto
import app.birthdaycalendar.friend.Friend
import app.birthdaycalendar.friend.edited
import app.birthdaycalendar.storage.FriendStore
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Adds a Friend by hand ([friend] null) or edits one. Edits to Facebook fields become Owner Edits.
 * With [fromContact], adds that Contact: name filled in, Contact photo kept, the owner types the Birthday.
 * [step] (e.g. "2 of 5") shows when adding several Contacts in a row; then Cancel becomes Skip.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendEditScreen(
    store: FriendStore,
    friend: Friend?,
    fromContact: PhoneContact? = null,
    step: String? = null,
    onDone: (savedId: Long?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf(friend?.name ?: fromContact?.name.orEmpty()) }
    var month by rememberSaveable { mutableStateOf(friend?.birthday?.month ?: 1) }
    var day by rememberSaveable { mutableStateOf(friend?.birthday?.day?.toString().orEmpty()) }
    var year by rememberSaveable { mutableStateOf(friend?.birthYear?.toString().orEmpty()) }
    var monthMenu by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var pickedPhoto by rememberSaveable { mutableStateOf<Uri?>(null) }
    var removeOwnPhoto by rememberSaveable { mutableStateOf(false) }

    val birthday = day.toIntOrNull()?.let { Birthday(month, it) }?.takeIf { it.isValid() }
    val birthYear = year.toIntOrNull()
    val yearOk = year.isBlank() || (birthYear != null && birthYear in 1900..LocalDate.now().year)
    val canSave = name.isNotBlank() && birthday != null && yearOk

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) { pickedPhoto = uri; removeOwnPhoto = false }
    }

    fun save() = scope.launch {
        val b = birthday ?: return@launch
        val id = if (friend == null && fromContact != null) {
            val photo = withContext(Dispatchers.IO) { runCatching { readContactPhoto(context, fromContact.contactId) }.getOrNull() }
            store.addFromContacts(listOf(Friend(id = 0, name = name.trim(), birthday = b, birthYear = birthYear) to photo)).single()
        } else if (friend == null) {
            store.addFriend(Friend(id = 0, name = name.trim(), birthday = b, birthYear = birthYear))
        } else {
            store.updateFriend(friend.edited(name.trim(), b, birthYear))
            friend.id
        }
        pickedPhoto?.let { uri -> store.setOwnPhoto(id, withContext(Dispatchers.IO) { squareJpeg(context, uri) }) }
        if (removeOwnPhoto) store.setOwnPhoto(id, null)
        onDone(id)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(if (friend == null) "Add Friend" else "Edit Friend")
                        step?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                },
                navigationIcon = { TextButton(onClick = { onDone(null) }) { Text(if (step != null) "Skip" else "Cancel") } },
                actions = { TextButton(onClick = { save() }, enabled = canSave) { Text("Save") } },
            )
        },
    ) { innerPadding ->
        Column(
            Modifier.padding(innerPadding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box {
                    OutlinedButton(onClick = { monthMenu = true }) {
                        Text(Month.of(month).getDisplayName(TextStyle.FULL, Locale.ENGLISH))
                    }
                    DropdownMenu(expanded = monthMenu, onDismissRequest = { monthMenu = false }) {
                        Month.entries.forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m.getDisplayName(TextStyle.FULL, Locale.ENGLISH)) },
                                onClick = { month = m.value; monthMenu = false },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    day, { day = it.filter(Char::isDigit).take(2) },
                    label = { Text("Day") }, singleLine = true,
                    isError = day.isNotEmpty() && birthday == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    year, { year = it.filter(Char::isDigit).take(4) },
                    label = { Text("Year (optional)") }, singleLine = true,
                    isError = !yearOk,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1.4f),
                )
            }
            if (friend?.facebookId != null) {
                Text(
                    "Your changes here are kept: a Facebook Sync won't overwrite them.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text("Photo", style = MaterialTheme.typography.titleMedium)
            Text(
                when {
                    pickedPhoto != null -> "New photo chosen"
                    removeOwnPhoto -> "Your photo will be removed"
                    friend != null && store.hasOwnPhoto(friend.id) -> "Using the photo you chose"
                    friend?.facebookId != null -> "Using the Facebook photo"
                    fromContact != null -> "Using the photo from Contacts, if it has one"
                    else -> "No photo: initials are shown"
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text("Choose photo") }
                if (friend != null && store.hasOwnPhoto(friend.id) && !removeOwnPhoto) {
                    TextButton(onClick = { removeOwnPhoto = true; pickedPhoto = null }) { Text("Remove my photo") }
                }
            }

            if (friend != null) {
                TextButton(onClick = { confirmDelete = true }, modifier = Modifier.padding(top = 24.dp)) {
                    Text("Delete Friend", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (confirmDelete && friend != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${friend.name}?") },
            text = {
                Text(
                    if (friend.facebookId != null && !friend.leftFacebook) {
                        "They will come back as a new Friend at the next Facebook Sync if they're still your friend there."
                    } else {
                        "Their Birthday, Reminder and photo will be removed."
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = { scope.launch { store.deleteFriend(friend.id); onDone(null) } }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

/** Centre-crops the picked image to a square and shrinks it to 256 px, so the widget stays light. */
private fun squareJpeg(context: android.content.Context, uri: Uri): ByteArray {
    val source = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, _, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }
    val side = minOf(source.width, source.height)
    val square = Bitmap.createBitmap(source, (source.width - side) / 2, (source.height - side) / 2, side, side)
    val small = Bitmap.createScaledBitmap(square, 256, 256, true)
    return ByteArrayOutputStream().also { small.compress(Bitmap.CompressFormat.JPEG, 85, it) }.toByteArray()
}
