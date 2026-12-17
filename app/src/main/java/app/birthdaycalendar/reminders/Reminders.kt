package app.birthdaycalendar.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import app.birthdaycalendar.BirthdayApp
import app.birthdaycalendar.MainActivity
import app.birthdaycalendar.R
import app.birthdaycalendar.friend.Friend
import app.birthdaycalendar.storage.AppData
import app.birthdaycalendar.widget.BirthdayWidget
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Android side of Reminders: one exact alarm, always set for the next [ReminderBatch].
 * When it fires, every Friend in the batch gets a notification and the alarm is re-armed.
 */
object Reminders {
    private const val CHANNEL = "birthdays"
    private const val EXTRA_AT = "at"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL, "Birthday reminders", NotificationManager.IMPORTANCE_HIGH)
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun reschedule(context: Context, data: AppData, after: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault())) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val batch = nextReminderBatch(data.friends, data.settings.defaultReminderTime, after)
        val placeholder = alarmIntent(context, 0L)
        if (batch == null) {
            alarms.cancel(placeholder)
            return
        }
        val at = batch.at.toInstant().toEpochMilli()
        val operation = alarmIntent(context, at)
        if (alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
        }
    }

    /** Called when the alarm for [atMillis] fires. */
    internal fun fire(context: Context, atMillis: Long) {
        val app = context.applicationContext as BirthdayApp
        val data = app.store.data.value
        val at = ZonedDateTime.ofInstant(Instant.ofEpochMilli(atMillis), ZoneId.systemDefault())
        val batch = nextReminderBatch(data.friends, data.settings.defaultReminderTime, at.minusSeconds(1))
        if (batch != null && batch.at.isEqual(at)) {
            batch.reminders.forEach {
                when (it.kind) {
                    ReminderKind.ON_THE_DAY -> notify(context, it.friend, app, at)
                    ReminderKind.WEEK_AHEAD -> notifyWeekAhead(context, it.friend, app, at)
                }
            }
        }
        val now = ZonedDateTime.now(ZoneId.systemDefault())
        reschedule(context, data, after = if (now.isAfter(at)) now else at)
    }

    private fun notify(context: Context, friend: Friend, app: BirthdayApp, at: ZonedDateTime) {
        val firstName = friend.name.substringBefore(' ')
        val age = friend.birthYear?.let { at.year - it }
        val title = if (age != null) "$firstName turns $age today 🎂" else "It's $firstName's birthday today 🎂"
        val open = friend.profileLink
            ?.let { Intent(Intent.ACTION_VIEW, Uri.parse(it)) }
            ?: Intent(context, MainActivity::class.java)
        val photo = app.store.photoFile(friend)?.let { BitmapFactory.decodeFile(it.path) }

        val notification = android.app.Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_candle)
            .setContentTitle(title)
            .setContentText(if (friend.profileLink != null) "Tap to open their Facebook profile" else friend.name)
            .setLargeIcon(photo)
            .setAutoCancel(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    context, friend.id.toInt(), open,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
            .build()
        context.getSystemService(NotificationManager::class.java).notify(friend.id.toInt(), notification)
    }

    /** A Close Friend's birthday is a week away; opens their page in the app, gift ideas included. */
    private fun notifyWeekAhead(context: Context, friend: Friend, app: BirthdayApp, at: ZonedDateTime) {
        val firstName = friend.name.substringBefore(' ')
        val day = at.toLocalDate().plusDays(WEEK_AHEAD_DAYS)
        val ideas = friend.giftIdeas.trim()
        val text = if (ideas.isNotEmpty()) "Gift ideas: $ideas" else "Birthday on ${day.format(WEEK_AHEAD_DAY)}. Time to plan a gift?"
        val open = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(BirthdayWidget.EXTRA_FRIEND_ID, friend.id)
        val notification = android.app.Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_candle)
            .setContentTitle("$firstName's birthday is in a week 🎁")
            .setContentText(text)
            .setStyle(android.app.Notification.BigTextStyle().bigText(text))
            .setLargeIcon(app.store.photoFile(friend)?.let { BitmapFactory.decodeFile(it.path) })
            .setAutoCancel(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    context, WEEK_AHEAD_ID_OFFSET + friend.id.toInt(), open,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
            .build()
        context.getSystemService(NotificationManager::class.java)
            .notify(WEEK_AHEAD_ID_OFFSET + friend.id.toInt(), notification)
    }

    /** Keeps week-ahead notifications from replacing on-the-day ones for the same Friend. */
    private const val WEEK_AHEAD_ID_OFFSET = 1 shl 30
    private val WEEK_AHEAD_DAY = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH)

    private fun alarmIntent(context: Context, atMillis: Long): PendingIntent =
        PendingIntent.getBroadcast(
            context, 0,
            Intent(context, ReminderAlarmReceiver::class.java).putExtra(EXTRA_AT, atMillis),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    internal fun atFrom(intent: Intent) = intent.getLongExtra(EXTRA_AT, 0L)
}

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Reminders.fire(context, Reminders.atFrom(intent))
}

/** Alarms are lost on reboot and depend on the clock and time zone, so re-arm on those events. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as BirthdayApp
        Reminders.reschedule(context, app.store.data.value)
        app.syncReminderSchedule()
        app.widgetMidnight()
    }
}
