package app.birthdaycalendar.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.birthdaycalendar.birthday.persian
import app.birthdaycalendar.birthday.toShamsi
import app.birthdaycalendar.birthday.upcoming
import app.birthdaycalendar.friend.Friend
import app.birthdaycalendar.reminders.nextWeekAheadAt
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val BIRTHDAY = DateTimeFormatter.ofPattern("MMMM d", Locale.ENGLISH)
private val WEEK_AHEAD = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
private val NEXT = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendScreen(
    friend: Friend,
    photo: File?,
    defaultReminderTime: LocalTime,
    shamsi: Boolean,
    onChange: (Friend) -> Unit,
    onEdit: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val askForNotifications = rememberAskForNotifications()
    var pickingTime by rememberSaveable { mutableStateOf(false) }
    var editingGiftIdeas by rememberSaveable { mutableStateOf(false) }
    val next = upcoming(listOf(friend), LocalDate.now()).single()
    val firstName = friend.name.substringBefore(' ')

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = { IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") } },
            )
        },
    ) { inner ->
        Column(
            Modifier.padding(inner).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            FriendAvatar(friend.name, photo, size = 168.dp)
            Text(friend.name, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Surface(
                shape = CircleShape,
                color = if (next.daysUntil <= 1) MaterialTheme.colorScheme.tertiaryContainer
                else MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    when (next.daysUntil) {
                        0L -> "Birthday today"
                        1L -> "Birthday tomorrow"
                        else -> "Birthday in ${next.daysUntil} days"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                )
            }
            if (friend.leftFacebook) {
                Text("No longer on Facebook", color = MaterialTheme.colorScheme.error)
            }

            InfoCard {
                InfoRow("Birthday", next.date.format(BIRTHDAY))
                if (shamsi) InfoRow("Shamsi", next.date.toShamsi().persian())
                friend.birthYear?.let { InfoRow("Born", "$it") }
                InfoRow(if (next.ageTurning != null) "Turns ${next.ageTurning}" else "Next", next.date.format(NEXT))
            }

            friend.profileLink?.let { link ->
                FilledTonalButton(
                    onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link))) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Open Facebook profile") }
            }

            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Remind me", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "A notification on $firstName's birthday",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = friend.reminderOn,
                        onCheckedChange = { on ->
                            if (on) askForNotifications()
                            onChange(friend.copy(reminderOn = on))
                        },
                    )
                }
                if (friend.reminderOn) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val personal = friend.personalReminderTime
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text((personal ?: defaultReminderTime).format(TIME), style = MaterialTheme.typography.titleLarge)
                            Text(
                                if (personal != null) "Just for $firstName" else "Default time",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (personal != null) {
                            TextButton(onClick = { onChange(friend.copy(personalReminderTime = null)) }) { Text("Use default") }
                        }
                        TextButton(onClick = { pickingTime = true }) { Text("Change") }
                    }
                }
            }

            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Close Friend", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (friend.closeFriend) "Reminder a week before, next on ${weekAheadDate(friend, defaultReminderTime).format(WEEK_AHEAD)}"
                            else "Get a reminder a week before, with gift ideas",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = friend.closeFriend,
                        thumbContent = { Icon(Icons.Filled.Star, contentDescription = null, Modifier.size(16.dp)) },
                        onCheckedChange = { on ->
                            if (on) askForNotifications()
                            // A Close Friend obviously gets the on-the-day Reminder too; it can still be turned off.
                            onChange(friend.copy(closeFriend = on, reminderOn = friend.reminderOn || on))
                        },
                    )
                }
                if (friend.closeFriend) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text("Gift ideas", style = MaterialTheme.typography.titleMedium)
                            Text(
                                friend.giftIdeas.ifBlank { "Nothing yet" },
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (friend.giftIdeas.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        TextButton(onClick = { editingGiftIdeas = true }) {
                            Text(if (friend.giftIdeas.isBlank()) "Add" else "Edit")
                        }
                    }
                }
            }
        }
    }

    if (editingGiftIdeas) {
        GiftIdeasDialog(
            firstName = firstName,
            initial = friend.giftIdeas,
            onSave = { onChange(friend.copy(giftIdeas = it.trim())); editingGiftIdeas = false },
            onDismiss = { editingGiftIdeas = false },
        )
    }

    if (pickingTime) {
        TimeDialog(
            title = "Remind me at",
            initial = friend.personalReminderTime ?: defaultReminderTime,
            onPick = { onChange(friend.copy(personalReminderTime = it)); pickingTime = false },
            onDismiss = { pickingTime = false },
        )
    }
}

/** When this Friend's next Week-ahead Reminder fires; if this year's has passed, it's next year's. */
private fun weekAheadDate(friend: Friend, defaultTime: LocalTime): LocalDate =
    nextWeekAheadAt(friend.copy(closeFriend = true), defaultTime, ZonedDateTime.now())!!.toLocalDate()

@Composable
private fun GiftIdeasDialog(firstName: String, initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gift ideas for $firstName") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Books they mentioned, sizes, wish lists…") },
                minLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun InfoCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}
