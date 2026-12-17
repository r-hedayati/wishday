package app.birthdaycalendar.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import app.birthdaycalendar.BirthdayApp
import app.birthdaycalendar.MainActivity
import app.birthdaycalendar.R
import app.birthdaycalendar.birthday.UpcomingBirthday
import app.birthdaycalendar.birthday.persian
import app.birthdaycalendar.birthday.toShamsi
import app.birthdaycalendar.birthday.upcoming
import app.birthdaycalendar.settings.CalendarSystem
import app.birthdaycalendar.storage.FriendStore
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.Objects
import kotlinx.coroutines.launch

/** Home-screen widget: upcoming birthdays with round photos in a list that scrolls; today's are highlighted. */
class BirthdayWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val store = (context.applicationContext as BirthdayApp).store
        provideContent {
            val data by store.data.collectAsState()
            // Reading the stamp makes a refresh recompose, so "today" and "in N days" are re-worked out.
            currentState(WidgetRefresh.RENDERED_DAY)
            val today = LocalDate.now()
            val theme = data.settings.widgetTheme
            val shamsi = data.settings.calendar == CalendarSystem.SHAMSI
            GlanceTheme {
                val palette = widgetPalette(theme)
                Content(
                    today = today,
                    items = upcoming(data.friends, today).take(MAX_ROWS),
                    store = store,
                    colors = palette?.let(::fixedColors) ?: wallpaperColors(),
                    shamsi = shamsi,
                    // Part of every row's id: when the look changes, the launcher gets new rows instead of
                    // reusing old ones in the old colours.
                    look = Objects.hash(theme, today, shamsi, data.photoVersion),
                )
            }
        }
    }

    companion object {
        const val EXTRA_FRIEND_ID = "friend_id"
        /** Enough to scroll through the coming weeks while keeping the update small (photos are inside it). */
        private const val MAX_ROWS = 30
    }
}

class BirthdayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BirthdayWidget()
}

/** The widget's colour roles; every element takes its colour from here. */
private class WidgetColors(
    val background: GlanceModifier,
    val card: ColorProvider,
    val text: ColorProvider,
    val subtext: ColorProvider,
    val accent: ColorProvider,
    val today: ColorProvider,
    val onToday: ColorProvider,
)

private fun fixedColors(p: WidgetPalette) = WidgetColors(
    GlanceModifier.background(ImageProvider(gradient(p.top, p.bottom)), ContentScale.FillBounds),
    ColorProvider(p.card), ColorProvider(p.text), ColorProvider(p.subtext),
    ColorProvider(p.accent), ColorProvider(p.today), ColorProvider(p.onToday),
)

@Composable
private fun wallpaperColors() = GlanceTheme.colors.run {
    WidgetColors(
        GlanceModifier.background(widgetBackground),
        surface, onSurface, onSurfaceVariant, primary, primary, onPrimary,
    )
}

/** A small diagonal gradient; stretched to the widget's size it stays smooth. */
private fun gradient(top: Color, bottom: Color): Bitmap {
    val size = 64
    return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
        Canvas(this).drawPaint(
            Paint().apply {
                shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), top.toArgb(), bottom.toArgb(), Shader.TileMode.CLAMP)
            },
        )
    }
}

private val DATE = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
private val HEADER_DATE = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
private val ROW_HEIGHT = 60.dp

@Composable
private fun Content(today: LocalDate, items: List<UpcomingBirthday>, store: FriendStore, colors: WidgetColors, shamsi: Boolean, look: Int) {
    // Tapping anywhere that isn't a Friend's row or the refresh button opens the app.
    val openApp = actionStartActivity(Intent().setClassName("app.birthdaycalendar", MainActivity::class.java.name))
    Column(
        GlanceModifier.fillMaxSize().then(colors.background).cornerRadius(24.dp)
            .clickable(openApp)
            .padding(start = 12.dp, end = 12.dp, top = 10.dp),
    ) {
        // The date shown is the day the widget last refreshed, so a stale widget is easy to spot.
        Row(GlanceModifier.fillMaxWidth().padding(start = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(
                ImageProvider(R.drawable.ic_candle),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.accent),
                modifier = GlanceModifier.size(22.dp),
            )
            Spacer(GlanceModifier.width(6.dp))
            Column(GlanceModifier.defaultWeight().clickable(openApp)) {
                Text("Birthdays", style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp, color = colors.accent))
                Text(
                    today.format(HEADER_DATE) + if (shamsi) "   " + today.toShamsi().persian() else "",
                    maxLines = 1,
                    style = TextStyle(fontSize = 12.sp, color = colors.subtext),
                )
            }
            Image(
                ImageProvider(R.drawable.ic_refresh),
                contentDescription = "Refresh",
                colorFilter = ColorFilter.tint(colors.accent),
                modifier = GlanceModifier.size(40.dp).cornerRadius(20.dp).background(colors.card).padding(9.dp)
                    .clickable(actionRunCallback<RefreshAction>()),
            )
        }
        if (items.isEmpty()) {
            Text("No Friends yet", style = TextStyle(color = colors.subtext), modifier = GlanceModifier.padding(4.dp))
        } else {
            LazyColumn(GlanceModifier.fillMaxSize()) {
                items(items, itemId = { rowId(it.friend.id, look) }) { item ->
                    Box(GlanceModifier.padding(top = 6.dp)) { Row(item, store.photoFile(item.friend), colors, shamsi) }
                }
                // Room under the last row so it isn't cut by the rounded corner.
                item { Spacer(GlanceModifier.height(12.dp)) }
            }
        }
    }
}

/** A row's id is the Friend plus the current look, and never negative (Glance keeps those for itself). */
private fun rowId(friendId: Long, look: Int): Long = ((friendId and 0xFFFFFFF) shl 32) or (look.toLong() and 0xFFFFFFFF)

@Composable
private fun Row(item: UpcomingBirthday, photo: File?, colors: WidgetColors, shamsi: Boolean) {
    val isToday = item.daysUntil == 0L
    val text = if (isToday) colors.onToday else colors.text
    val subtext = if (isToday) colors.onToday else colors.subtext
    val open = Intent().setClassName("app.birthdaycalendar", MainActivity::class.java.name)
        .putExtra(BirthdayWidget.EXTRA_FRIEND_ID, item.friend.id)
    Row(
        GlanceModifier.fillMaxWidth().height(ROW_HEIGHT - 6.dp).cornerRadius(18.dp)
            .background(if (isToday) colors.today else colors.card)
            .padding(horizontal = 8.dp)
            .clickable(actionStartActivity(open)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(item.friend.name, photo, colors)
        Spacer(GlanceModifier.width(10.dp))
        Column(GlanceModifier.defaultWeight()) {
            Text(item.friend.name, maxLines = 1, style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp, color = text))
            Text(
                listOfNotNull(
                    item.date.format(DATE),
                    item.date.toShamsi().persian(withYear = false).takeIf { shamsi },
                    item.ageTurning?.let { "turns $it" },
                ).joinToString(",  "),
                maxLines = 1,
                style = TextStyle(fontSize = 12.sp, color = subtext),
            )
        }
        Spacer(GlanceModifier.width(6.dp))
        Text(
            when (item.daysUntil) {
                0L -> "Today"
                1L -> "Tomorrow"
                else -> "${item.daysUntil} days"
            },
            style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (isToday) colors.onToday else colors.accent),
        )
    }
}

@Composable
private fun Avatar(name: String, photo: File?, colors: WidgetColors) {
    val bitmap = photo?.let(::widgetPhoto)
    val round = GlanceModifier.size(40.dp).cornerRadius(20.dp)
    if (bitmap != null) {
        Image(ImageProvider(bitmap), contentDescription = null, modifier = round)
    } else {
        Box(round.background(colors.today), contentAlignment = Alignment.Center) {
            Text(
                name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() },
                style = TextStyle(fontWeight = FontWeight.Bold, color = colors.onToday),
            )
        }
    }
}

/**
 * Photos travel inside the widget update, which has a size limit, so each is shrunk to at most
 * [PHOTO_PX] square. Facebook photos are already small; photos the owner picked can be full camera size.
 */
private fun widgetPhoto(file: File): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= PHOTO_PX) sample *= 2
    val decoded = BitmapFactory.decodeFile(
        file.path,
        BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.RGB_565 },
    ) ?: return null
    // Centre square crop, then scale down if still too big.
    val side = minOf(decoded.width, decoded.height)
    val square = Bitmap.createBitmap(decoded, (decoded.width - side) / 2, (decoded.height - side) / 2, side, side)
    return if (side > PHOTO_PX) Bitmap.createScaledBitmap(square, PHOTO_PX, PHOTO_PX, true) else square
}

private const val PHOTO_PX = 96

/** "in N days" changes at midnight, so the widget is redrawn once a day. */
object WidgetRefresh {
    val RENDERED_DAY = stringPreferencesKey("rendered_day")

    /** Redraws every Birthdays widget for today. Used by the refresh button, midnight and data changes. */
    suspend fun updateNow(context: Context) {
        val today = LocalDate.now().toString()
        GlanceAppWidgetManager(context).getGlanceIds(BirthdayWidget::class.java).forEach { id ->
            updateAppWidgetState(context, id) { it[RENDERED_DAY] = today }
            BirthdayWidget().update(context, id)
        }
    }

    fun scheduleMidnight(context: Context) {
        val zone = ZoneId.systemDefault()
        val next = ZonedDateTime.of(LocalDate.now(zone).plusDays(1), LocalTime.of(0, 1), zone)
        context.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            next.toInstant().toEpochMilli(),
            PendingIntent.getBroadcast(
                context, 3, Intent(context, MidnightReceiver::class.java), PendingIntent.FLAG_IMMUTABLE,
            ),
        )
    }
}

class MidnightReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as BirthdayApp
        val pending = goAsync()
        WidgetRefresh.scheduleMidnight(context)
        app.appScope.launch {
            try { WidgetRefresh.updateNow(context) } finally { pending.finish() }
        }
    }
}

class RefreshAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        WidgetRefresh.updateNow(context)
        WidgetRefresh.scheduleMidnight(context)
    }
}
