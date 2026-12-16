package app.birthdaycalendar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.birthdaycalendar.birthday.Birthday
import app.birthdaycalendar.sync.SyncPreview
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/** Shows what a Facebook Sync found. Nothing changes until the owner taps Apply. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncPreviewScreen(
    preview: SyncPreview,
    foundCount: Int,
    applying: String?,
    onApply: () -> Unit,
    onDiscard: () -> Unit,
) {
    val nothingRead = foundCount == 0
    val upToDate = !nothingRead && preview.newFriends.isEmpty() && preview.changes.isEmpty() &&
        preview.leftFacebook.isEmpty() && preview.backOnFacebook.isEmpty()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Sync Preview") }) },
        bottomBar = {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (applying != null) {
                    Text(applying)
                } else {
                    OutlinedButton(onClick = onDiscard, modifier = Modifier.weight(1f)) {
                        Text(if (nothingRead) "Close" else "Discard")
                    }
                    if (!nothingRead) Button(onClick = onApply, modifier = Modifier.weight(1f)) { Text("Apply") }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            contentPadding = innerPadding,
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item {
                Text(
                    when {
                        nothingRead -> "Couldn't read any birthdays from Facebook's page. Nothing was changed."
                        upToDate -> "Found $foundCount friends on Facebook. Everything is up to date."
                        else -> "Found $foundCount friends on Facebook."
                    },
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
            preview.incompleteReason?.takeIf { !nothingRead }?.let { reason ->
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Text(
                            "Incomplete Sync: $reason. New friends and changes can still be applied, " +
                                "but nobody will be marked as no longer on Facebook.",
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
            section("New Friends", preview.newFriends.map { "${it.name} · ${it.birthday.label()}" })
            section("Changed", preview.changes.map { c ->
                "${c.after.name}: ${c.before.birthday.label()}${c.before.birthYear?.let { " $it" } ?: ""} → " +
                    "${c.after.birthday.label()}${c.after.birthYear?.let { " $it" } ?: ""}"
            })
            section("No longer on Facebook", preview.leftFacebook.map { it.name })
            section("Back on Facebook", preview.backOnFacebook.map { it.name })
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.section(title: String, lines: List<String>) {
    if (lines.isEmpty()) return
    item {
        Text(
            "$title (${lines.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
        )
    }
    items(lines) { Text(it, style = MaterialTheme.typography.bodyMedium) }
}

private fun Birthday.label() = "${Month.of(month).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)} $day"
