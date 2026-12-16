package app.birthdaycalendar

import android.app.Application
import app.birthdaycalendar.reminders.Reminders
import app.birthdaycalendar.storage.FriendStore
import app.birthdaycalendar.sync.SyncReminder
import app.birthdaycalendar.widget.WidgetRefresh
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

class BirthdayApp : Application() {
    lateinit var store: FriendStore
        private set
    val appScope: CoroutineScope = MainScope()

    fun widgetMidnight() = WidgetRefresh.scheduleMidnight(this)

    fun syncReminderSchedule() = SyncReminder.schedule(this, store.data.value.settings)

    override fun onCreate() {
        super.onCreate()
        store = FriendStore(filesDir)
        Reminders.createChannel(this)
        WidgetRefresh.scheduleMidnight(this)
        // Any change to Friends or settings (edits, imports, syncs) re-arms the single reminder alarm.
        appScope.launch {
            store.data.collect {
                Reminders.reschedule(this@BirthdayApp, it)
                SyncReminder.schedule(this@BirthdayApp, it.settings)
                WidgetRefresh.updateNow(this@BirthdayApp)
            }
        }
    }
}
