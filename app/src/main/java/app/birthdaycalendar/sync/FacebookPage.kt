package app.birthdaycalendar.sync

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONObject
import java.util.Locale

// No trailing slash: right after a login Facebook once answered ".../birthdays/" with a permanent
// redirect to its events discovery page, and the WebView kept reusing that redirect.
const val BIRTHDAYS_URL = "https://www.facebook.com/events/birthdays"

/** What the capture script reports from inside the Facebook page. */
sealed interface PageEvent {
    data class Data(val text: String) : PageEvent
    data class Progress(val round: Int) : PageEvent
    data object Reading : PageEvent
    data object Done : PageEvent
    /** The page's renderer crashed or was killed for memory; the WebView is dead. */
    data object Stopped : PageEvent
}

/**
 * A WebView showing facebook.com with the owner's own login session (cookies stay in the
 * WebView, the app never sees the password), with the capture script injected at document
 * start, before Facebook's own scripts run.
 */
@SuppressLint("SetJavaScriptEnabled", "RequiresFeature")
fun facebookWebView(context: Context, onEvent: (PageEvent) -> Unit): WebView {
    check(WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) { "WebView too old" }
    check(WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) { "WebView too old" }
    val origins = setOf("https://www.facebook.com")
    return WebView(context).apply {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        // The desktop site is the one whose birthdays data the prototype verified.
        settings.userAgentString = desktopUserAgent(context)
        webViewClient = BackToBirthdays { onEvent(PageEvent.Stopped) }
        val webView = this
        CookieManager.getInstance().apply {
            setAcceptThirdPartyCookies(webView, true)
            // Without this, Facebook guesses a language for the login page and once picked Arabic.
            // Once logged in, the Facebook account's own language setting takes over.
            setCookie("https://www.facebook.com", "locale=${facebookLocale()}; Domain=.facebook.com; Path=/; Secure")
        }

        WebViewCompat.addWebMessageListener(this, "BirthdayBridge", origins) { _, message, _, _, _ ->
            message.data?.let(::toEvent)?.let(onEvent)
        }
        val script = context.assets.open("fb-capture.js").bufferedReader().use { it.readText() }
        WebViewCompat.addDocumentStartJavaScript(this, script, origins)
    }
}

/**
 * After logging in, Facebook lands on its feed or events page instead of returning to Birthdays.
 * Once the owner is logged in, open Birthdays ourselves, at most once so a redirect can't loop.
 */
private class BackToBirthdays(private val onStopped: () -> Unit) : WebViewClient() {
    private var sent = false

    /** Without this, a crashed or memory-killed Facebook page takes the whole app down with it. */
    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
        (view.parent as? ViewGroup)?.removeView(view)
        view.destroy()
        onStopped()
        return true
    }

    override fun onPageFinished(view: WebView, url: String) {
        if (sent) return
        val path = Uri.parse(url).path.orEmpty()
        val loggedIn = CookieManager.getInstance().getCookie("https://www.facebook.com")
            ?.split(';')?.any { it.trim().startsWith("c_user=") } == true
        val stillLoggingIn = listOf("/login", "/checkpoint", "/two_step_verification", "/auth", "/recover")
            .any { path.startsWith(it) }
        if (Uri.parse(url).host == "www.facebook.com" && loggedIn && !stillLoggingIn && !path.startsWith("/events/birthdays")) {
            sent = true
            view.loadUrl(BIRTHDAYS_URL)
        }
    }
}

private fun toEvent(json: String): PageEvent? = runCatching {
    val o = JSONObject(json)
    when (o.getString("type")) {
        "data" -> PageEvent.Data(o.getString("text"))
        "progress" -> PageEvent.Progress(o.getInt("round"))
        "status" -> PageEvent.Reading
        "done" -> PageEvent.Done
        else -> null
    }
}.getOrNull()

/** The phone's language in Facebook's form, e.g. en_US or fa_IR (Facebook has no en_CA, so English is en_US). */
private fun facebookLocale(): String {
    val phone = Locale.getDefault()
    return when {
        phone.language == "en" -> "en_US"
        phone.country.isNotEmpty() -> "${phone.language}_${phone.country}"
        else -> "en_US"
    }
}

/** Desktop Chrome user agent using the same Chrome version as the phone's WebView. */
private fun desktopUserAgent(context: Context): String {
    val chrome = Regex("""Chrome/([\d.]+)""").find(WebSettings.getDefaultUserAgent(context))?.groupValues?.get(1)
        ?: "140.0.0.0"
    return "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$chrome Safari/537.36"
}
