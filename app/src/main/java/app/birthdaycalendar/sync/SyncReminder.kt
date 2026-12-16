package app.birthdaycalendar.sync

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.birthdaycalendar.BirthdayApp
import app.birthdaycalendar.MainActivity
import app.birthdaycalendar.R
import app.birthdaycalendar.settings.Settings
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Prompts the owner when a Facebook Sync falls due under the Sync Schedule. It only prompts:
 * the sync itself runs when the owner taps the notification.
 */
object SyncReminder {
    const val EXTRA_OPEN_SYNC = "open_sync"
    private const val NOTIFICATION_ID = Int.MAX_VALUE
    private const val PREFS = "sync_reminder"
    private const val NOTIFIED_FOR = "notified_for"

    fun schedule(context: Context, settings: Settings) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val operation = PendingIntent.getBroadcast(
            context, 1, Intent(context, SyncDueReceiver::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val due = dueAt(settings)
        if (due == null) {
            alarms.cancel(operation)
            return
        }
        val at = maxOf(due.toInstant().toEpochMilli(), System.currentTimeMillis() + 5_000)
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
    }

    /** Posts the prompt once per due date, so dismissing it isn't undone by later edits. */
    internal fun notifyIfDue(context: Context, settings: Settings) {
        val due = dueAt(settings) ?: return
        if (due.isAfter(ZonedDateTime.now())) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val key = due.toInstant().toEpochMilli()
        if (prefs.getLong(NOTIFIED_FOR, -1) == key) return
        prefs.edit().putLong(NOTIFIED_FOR, key).apply()

        val open = Intent(context, MainActivity::class.java)
            .putExtra(EXTRA_OPEN_SYNC, true)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val notification = Notification.Builder(context, "birthdays")
            .setSmallIcon(R.drawable.ic_candle)
            .setContentTitle("Time for a Facebook Sync")
            .setContentText("Tap to update your friends' birthdays from Facebook")
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(PendingIntent.getActivity(context, 2, open, PendingIntent.FLAG_IMMUTABLE))
            .build()
        context.getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification)
    }

    fun dismiss(context: Context) =
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)

    private fun dueAt(settings: Settings): ZonedDateTime? {
        val zone = ZoneId.systemDefault()
        return syncDueAt(settings.lastFacebookSync?.atZone(zone), settings.syncSchedule, ZonedDateTime.now(zone))
    }
}

class SyncDueReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as BirthdayApp
        SyncReminder.notifyIfDue(context, app.store.data.value.settings)
    }
}
