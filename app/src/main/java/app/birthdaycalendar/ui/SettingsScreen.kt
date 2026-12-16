package app.birthdaycalendar.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.birthdaycalendar.settings.WidgetTheme
import app.birthdaycalendar.widget.label
import app.birthdaycalendar.widget.widgetPalette
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.birthdaycalendar.backup.readBackup
import app.birthdaycalendar.backup.writeBackup
import app.birthdaycalendar.storage.AppData
import app.birthdaycalendar.settings.SyncSchedule
import app.birthdaycalendar.storage.FriendStore
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val LAST_SYNC = DateTimeFormatter.ofPattern("MMM d, yyyy 'at' HH:mm", Locale.ENGLISH)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    store: FriendStore,
    data: AppData,
    onSyncNow: () -> Unit,
    onImportContacts: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val askForNotifications = rememberAskForNotifications()
    var message by remember { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    var pickingTime by remember { mutableStateOf(false) }
    // Bumped after returning from system screens so permission states are re-read.
    var recheck by remember { mutableIntStateOf(0) }
    val friendCount = data.friends.size
    val remindersOn = data.friends.count { it.reminderOn }

    fun import(uri: Uri) = scope.launch {
        message = try {
            val content = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)!!.use { readBackup(it) }
            }
            store.restore(content)
            "Restored ${content.friends.size} Friends and ${content.photos.size} photos."
        } catch (e: Exception) {
            "Couldn't read this Backup File. Nothing was changed. (${e.javaClass.simpleName})"
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { if (friendCount == 0) import(uri) else pendingImport = uri }
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            message = try {
                val content = store.backupContent()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "wt")!!.use { writeBackup(it, content) }
                }
                "Saved ${content.friends.size} Friends and ${content.photos.size} photos. Keep this file somewhere safe."
            } catch (e: Exception) {
                "Couldn't save the Backup File. (${e.javaClass.simpleName})"
            }
        }
    }
    val systemScreen = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { recheck++ }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding).verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            message?.let {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(it, Modifier.padding(16.dp)) }
            }

            SectionTitle("Reminders")
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(data.settings.defaultReminderTime.format(TIME), style = MaterialTheme.typography.titleLarge)
                        Text("Default reminder time", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { pickingTime = true }) { Text("Change") }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Reminders are on for $remindersOn of $friendCount Friends")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { askForNotifications(); scope.launch { store.setAllReminders(true) } }) {
                        Text("Turn all on")
                    }
                    OutlinedButton(onClick = { scope.launch { store.setAllReminders(false) } }) { Text("Turn all off") }
                }

                recheck.let { } // read so the checks below re-run after returning from system screens
                val notificationsAllowed = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
                if (remindersOn > 0 && !notificationsAllowed) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Notifications are blocked, so Reminders can't appear.", color = MaterialTheme.colorScheme.error)
                    Button(onClick = {
                        systemScreen.launch(
                            Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName),
                        )
                    }) { Text("Allow notifications") }
                }
                val unrestricted = context.getSystemService(PowerManager::class.java)
                    .isIgnoringBatteryOptimizations(context.packageName)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (unrestricted) {
                    Text("Battery is unrestricted, so Reminders arrive on time.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text("The phone's battery saver may delay Reminders.")
                    Button(onClick = {
                        systemScreen.launch(
                            Intent(
                                AndroidSettings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                Uri.parse("package:${context.packageName}"),
                            ),
                        )
                    }) { Text("Allow unrestricted battery") }
                }
            }

            SectionTitle("Widget colour")
            InfoCard {
                WidgetColourPicker(
                    selected = data.settings.widgetTheme,
                    onSelect = { theme -> scope.launch { store.updateSettings(data.settings.copy(widgetTheme = theme)) } },
                )
            }

            SectionTitle("Facebook Sync")
            InfoCard {
                Text(
                    data.settings.lastFacebookSync
                        ?.let { "Last synced ${LAST_SYNC.format(it.atZone(ZoneId.systemDefault()))}" }
                        ?: "Not synced in this app yet",
                )
                Button(onClick = onSyncNow) { Text("Sync now") }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Remind me to sync", style = MaterialTheme.typography.titleMedium)
                listOf(
                    SyncSchedule.MONTHLY to "Monthly",
                    SyncSchedule.EVERY_3_MONTHS to "Every 3 months",
                    SyncSchedule.OFF to "Off",
                ).forEach { (schedule, label) ->
                    Row(
                        Modifier.fillMaxWidth().selectable(
                            selected = data.settings.syncSchedule == schedule,
                            onClick = { scope.launch { store.updateSettings(data.settings.copy(syncSchedule = schedule)) } },
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = data.settings.syncSchedule == schedule, onClick = null)
                        Text(label, Modifier.padding(start = 12.dp))
                    }
                }
            }

            SectionTitle("Contacts")
            InfoCard {
                Text(
                    "Add people who aren't on Facebook from the phone's Contacts that have a birthday.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = onImportContacts) { Text("Import from Contacts") }
            }

            SectionTitle("Backup File")
            InfoCard {
                Text(
                    "One unencrypted zip file with every Friend, setting and photo. Save it to Drive or your computer.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { exporter.launch("birthdays-backup-${java.time.LocalDate.now()}.zip") }) {
                        Text("Export")
                    }
                    OutlinedButton(onClick = { picker.launch(arrayOf("application/zip", "application/octet-stream")) }) {
                        Text("Import")
                    }
                }
            }
        }
    }

    if (pickingTime) {
        TimeDialog(
            title = "Default Reminder Time",
            initial = data.settings.defaultReminderTime,
            onPick = { t ->
                pickingTime = false
                scope.launch { store.updateSettings(data.settings.copy(defaultReminderTime = t)) }
            },
            onDismiss = { pickingTime = false },
        )
    }

    pendingImport?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("Replace all Friends?") },
            text = { Text("Your $friendCount Friends, their settings and photos will be replaced by the Backup File.") },
            confirmButton = { TextButton(onClick = { pendingImport = null; import(uri) }) { Text("Replace") } },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 16.dp, bottom = 4.dp),
    )
}

/** A row of colour swatches; the first follows the phone's wallpaper colours. */
@Composable
private fun WidgetColourPicker(selected: WidgetTheme, onSelect: (WidgetTheme) -> Unit) {
    val context = LocalContext.current
    val wallpaper = dynamicLightColorScheme(context)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        WidgetTheme.entries.forEach { theme ->
            val palette = widgetPalette(theme)
            val isSelected = theme == selected
            Box(
                Modifier.size(40.dp).clip(CircleShape)
                    .background(
                        palette?.let { Brush.linearGradient(listOf(it.top, it.bottom)) }
                            ?: SolidColor(wallpaper.primaryContainer),
                    )
                    .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape,
                    )
                    .selectable(selected = isSelected, onClick = { onSelect(theme) })
                    .semantics { contentDescription = theme.label },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(14.dp).clip(CircleShape).background(palette?.accent ?: wallpaper.primary))
            }
        }
    }
    Text(
        if (selected == WidgetTheme.WALLPAPER) "Wallpaper: follows your phone's colours and dark mode" else selected.label,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
