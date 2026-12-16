package app.birthdaycalendar.sync

import app.birthdaycalendar.settings.SyncSchedule
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SyncDueTest {

    private val now = ZonedDateTime.of(2026, 12, 14, 18, 0, 0, 0, ZoneId.of("America/Toronto"))

    @Test
    fun `a monthly sync falls due one month after the last one`() {
        assertEquals(now.plusMonths(1), syncDueAt(lastSync = now, schedule = SyncSchedule.MONTHLY, now = now))
    }

    @Test
    fun `an every-3-months sync falls due three months after the last one`() {
        assertEquals(now.plusMonths(3), syncDueAt(lastSync = now, schedule = SyncSchedule.EVERY_3_MONTHS, now = now))
    }

    @Test
    fun `a sync never done in the app is due now`() {
        assertEquals(now, syncDueAt(lastSync = null, schedule = SyncSchedule.MONTHLY, now = now))
    }

    @Test
    fun `no sync falls due when the schedule is off`() {
        assertNull(syncDueAt(lastSync = null, schedule = SyncSchedule.OFF, now = now))
    }
}
