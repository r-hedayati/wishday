package app.birthdaycalendar.ui

import android.webkit.CookieManager
import android.webkit.WebView
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.birthdaycalendar.sync.BIRTHDAYS_URL
import app.birthdaycalendar.sync.CapturedFriend
import app.birthdaycalendar.sync.PageEvent
import app.birthdaycalendar.sync.facebookWebView
import app.birthdaycalendar.sync.parseCapture

/** Facebook's Birthdays page inside the app. Reading starts by itself once the page is open. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncScreen(onFinished: (List<CapturedFriend>) -> Unit, onCancel: () -> Unit) {
    val found = remember { LinkedHashMap<String, CapturedFriend>() }
    var count by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("Log in to Facebook if asked. Reading starts on the Birthdays page.") }
    var finished by remember { mutableStateOf(false) }

    fun finish() {
        if (finished) return
        finished = true
        CookieManager.getInstance().flush() // keep the login for the next sync
        onFinished(found.values.toList())
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Facebook Sync") },
                navigationIcon = { TextButton(onClick = onCancel) { Text("Cancel") } },
                actions = { if (count > 0) TextButton(onClick = ::finish) { Text("Finish now") } },
            )
        },
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding).fillMaxSize()) {
            Text(
                status + if (count > 0) "  ·  $count friends found" else "",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    facebookWebView(context) { event ->
                        when (event) {
                            is PageEvent.Data -> {
                                parseCapture(listOf(event.text)).forEach { found[it.facebookId] = it }
                                count = found.size
                            }
                            PageEvent.Reading -> status = "Reading birthdays… please don't scroll"
                            is PageEvent.Progress -> status = "Reading birthdays… (step ${event.round})"
                            PageEvent.Done -> finish()
                            PageEvent.Stopped -> status = "The Facebook page stopped. Tap Cancel and start the sync again."
                        }
                    }.apply { loadUrl(BIRTHDAYS_URL) }
                },
                onRelease = WebView::destroy,
            )
        }
    }
}
