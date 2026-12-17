package app.birthdaycalendar.reminders

import app.birthdaycalendar.birthday.Birthday
import app.birthdaycalendar.friend.Friend
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderTimingTest {

    private val zone = ZoneId.of("America/Toronto")
    private val nine = LocalTime.of(9, 0)
    private val now = ZonedDateTime.of(2026, 12, 10, 14, 0, 0, 0, zone)

    @Test
    fun `a friend whose reminder is off gets no reminder`() {
        val friend = friend(month = 3, day = 14, reminderOn = false)

        assertNull(nextReminderAt(friend, defaultTime = nine, now = now))
    }

    @Test
    fun `a reminder fires on the birthday at the default reminder time`() {
        val friend = friend(month = 3, day = 14, reminderOn = true)

        assertEquals(
            ZonedDateTime.of(2027, 3, 14, 9, 0, 0, 0, zone),
            nextReminderAt(friend, defaultTime = nine, now = now),
        )
    }

    @Test
    fun `a personal reminder time replaces the default time`() {
        val friend = friend(month = 3, day = 14, reminderOn = true, personalReminderTime = LocalTime.of(0, 1))

        assertEquals(
            ZonedDateTime.of(2027, 3, 14, 0, 1, 0, 0, zone),
            nextReminderAt(friend, defaultTime = nine, now = now),
        )
    }

    @Test
    fun `a birthday today whose reminder time is still ahead fires today`() {
        val friend = friend(month = 12, day = 10, reminderOn = true, personalReminderTime = LocalTime.of(18, 0))

        assertEquals(
            ZonedDateTime.of(2026, 12, 10, 18, 0, 0, 0, zone),
            nextReminderAt(friend, defaultTime = nine, now = now),
        )
    }

    @Test
    fun `a birthday today whose reminder time has passed fires next year`() {
        val friend = friend(month = 12, day = 10, reminderOn = true)

        assertEquals(
            ZonedDateTime.of(2027, 12, 10, 9, 0, 0, 0, zone),
            nextReminderAt(friend, defaultTime = nine, now = now),
        )
    }

    @Test
    fun `a leap-day birthday is reminded on Feb 28 in a common year`() {
        val friend = friend(month = 2, day = 29, reminderOn = true)

        assertEquals(
            ZonedDateTime.of(2027, 2, 28, 9, 0, 0, 0, zone),
            nextReminderAt(friend, defaultTime = nine, now = now),
        )
    }

    @Test
    fun `the next reminder batch holds every friend due at the earliest moment`() {
        val sara = friend(month = 3, day = 14, reminderOn = true).copy(id = 1, name = "Sara")
        val omid = friend(month = 3, day = 14, reminderOn = true).copy(id = 2, name = "Omid")
        val early = friend(month = 3, day = 14, reminderOn = true, personalReminderTime = LocalTime.of(0, 1))
            .copy(id = 3, name = "Early")
        val later = friend(month = 4, day = 1, reminderOn = true).copy(id = 4, name = "Later")
        val off = friend(month = 1, day = 1, reminderOn = false).copy(id = 5, name = "Off")
        val all = listOf(sara, omid, early, later, off)

        val first = nextReminderBatch(all, defaultTime = nine, after = now)!!
        assertEquals(ZonedDateTime.of(2027, 3, 14, 0, 1, 0, 0, zone), first.at)
        assertEquals(listOf("Early"), first.reminders.map { it.friend.name })

        val second = nextReminderBatch(all, defaultTime = nine, after = first.at)!!
        assertEquals(ZonedDateTime.of(2027, 3, 14, 9, 0, 0, 0, zone), second.at)
        assertEquals(setOf("Sara", "Omid"), second.reminders.map { it.friend.name }.toSet())
    }

    @Test
    fun `there is no reminder batch when every reminder is off`() {
        assertNull(nextReminderBatch(listOf(friend(month = 3, day = 14, reminderOn = false)), nine, now))
    }

    @Test
    fun `only a close friend gets a week-ahead reminder`() {
        assertNull(nextWeekAheadAt(friend(month = 3, day = 14, reminderOn = true), nine, now))
    }

    @Test
    fun `a week-ahead reminder fires seven days before the birthday at the same time`() {
        val friend = friend(month = 3, day = 14, reminderOn = false, personalReminderTime = LocalTime.of(20, 0))
            .copy(closeFriend = true)

        assertEquals(
            ZonedDateTime.of(2027, 3, 7, 20, 0, 0, 0, zone),
            nextWeekAheadAt(friend, defaultTime = nine, now = now),
        )
    }

    @Test
    fun `a birthday less than a week away gets its week-ahead reminder next year`() {
        val friend = friend(month = 12, day = 14, reminderOn = false).copy(closeFriend = true)

        assertEquals(
            ZonedDateTime.of(2027, 12, 7, 9, 0, 0, 0, zone),
            nextWeekAheadAt(friend, defaultTime = nine, now = now),
        )
    }

    @Test
    fun `a week-ahead reminder still to come today fires today`() {
        val friend = friend(month = 12, day = 17, reminderOn = false, personalReminderTime = LocalTime.of(18, 0))
            .copy(closeFriend = true)

        assertEquals(
            ZonedDateTime.of(2026, 12, 10, 18, 0, 0, 0, zone),
            nextWeekAheadAt(friend, defaultTime = nine, now = now),
        )
    }

    @Test
    fun `a leap-day close friend is reminded a week before Feb 28 in a common year`() {
        val friend = friend(month = 2, day = 29, reminderOn = false).copy(closeFriend = true)

        assertEquals(
            ZonedDateTime.of(2027, 2, 21, 9, 0, 0, 0, zone),
            nextWeekAheadAt(friend, defaultTime = nine, now = now),
        )
    }

    @Test
    fun `a close friend's week-ahead and on-the-day reminders come in separate batches`() {
        val sara = friend(month = 3, day = 14, reminderOn = true).copy(closeFriend = true)

        val weekAhead = nextReminderBatch(listOf(sara), nine, now)!!
        assertEquals(ZonedDateTime.of(2027, 3, 7, 9, 0, 0, 0, zone), weekAhead.at)
        assertEquals(listOf(DueReminder(sara, ReminderKind.WEEK_AHEAD)), weekAhead.reminders)

        val onTheDay = nextReminderBatch(listOf(sara), nine, weekAhead.at)!!
        assertEquals(ZonedDateTime.of(2027, 3, 14, 9, 0, 0, 0, zone), onTheDay.at)
        assertEquals(listOf(DueReminder(sara, ReminderKind.ON_THE_DAY)), onTheDay.reminders)
    }

    private fun friend(
        month: Int,
        day: Int,
        reminderOn: Boolean,
        personalReminderTime: LocalTime? = null,
    ) = Friend(
        id = 1,
        name = "Sara",
        birthday = Birthday(month, day),
        reminderOn = reminderOn,
        personalReminderTime = personalReminderTime,
    )
}
