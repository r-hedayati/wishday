package app.birthdaycalendar.sync

import app.birthdaycalendar.settings.SyncSchedule
import java.time.ZonedDateTime

/** When the next Facebook Sync falls due under the Sync Schedule, or null when syncing is off. */
fun syncDueAt(lastSync: ZonedDateTime?, schedule: SyncSchedule, now: ZonedDateTime): ZonedDateTime? = when {
    schedule == SyncSchedule.OFF -> null
    lastSync == null -> now
    schedule == SyncSchedule.MONTHLY -> lastSync.plusMonths(1)
    else -> lastSync.plusMonths(3)
}
