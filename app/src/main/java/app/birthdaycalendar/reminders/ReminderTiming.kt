package app.birthdaycalendar.reminders

import app.birthdaycalendar.friend.Friend
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * When the Friend's next Reminder should fire, or null if their Reminder is off.
 * Reminders fire only on the Birthday itself, at the Personal Reminder Time if set,
 * otherwise at [defaultTime].
 */
fun nextReminderAt(friend: Friend, defaultTime: LocalTime, now: ZonedDateTime): ZonedDateTime? {
    if (!friend.reminderOn) return null
    val time = friend.personalReminderTime ?: defaultTime
    val thisTime = ZonedDateTime.of(friend.birthday.nextOccurrence(now.toLocalDate()), time, now.zone)
    if (thisTime.isAfter(now)) return thisTime
    val nextTime = friend.birthday.nextOccurrence(thisTime.toLocalDate().plusDays(1))
    return ZonedDateTime.of(nextTime, time, now.zone)
}

/**
 * When a Close Friend's next Week-ahead Reminder should fire: seven days before their Birthday,
 * at the same time as their Reminder. Null for anyone who isn't a Close Friend.
 */
fun nextWeekAheadAt(friend: Friend, defaultTime: LocalTime, now: ZonedDateTime): ZonedDateTime? {
    if (!friend.closeFriend) return null
    val time = friend.personalReminderTime ?: defaultTime
    fun weekBefore(birthday: LocalDate) = ZonedDateTime.of(birthday.minusDays(WEEK_AHEAD_DAYS), time, now.zone)
    val thisOne = weekBefore(friend.birthday.nextOccurrence(now.toLocalDate().plusDays(WEEK_AHEAD_DAYS)))
    if (thisOne.isAfter(now)) return thisOne
    return weekBefore(friend.birthday.nextOccurrence(thisOne.toLocalDate().plusDays(WEEK_AHEAD_DAYS + 1)))
}

const val WEEK_AHEAD_DAYS = 7L

enum class ReminderKind { ON_THE_DAY, WEEK_AHEAD }

data class DueReminder(val friend: Friend, val kind: ReminderKind)

/** The Reminders that fire together at [at]. */
data class ReminderBatch(val at: ZonedDateTime, val reminders: List<DueReminder>)

/**
 * The earliest Reminder strictly after [after], with every Reminder due at that same moment.
 * The app keeps a single alarm set for this batch, then asks again after it fires.
 */
fun nextReminderBatch(friends: List<Friend>, defaultTime: LocalTime, after: ZonedDateTime): ReminderBatch? {
    val due = friends.flatMap { f ->
        listOfNotNull(
            nextReminderAt(f, defaultTime, after)?.let { DueReminder(f, ReminderKind.ON_THE_DAY) to it },
            nextWeekAheadAt(f, defaultTime, after)?.let { DueReminder(f, ReminderKind.WEEK_AHEAD) to it },
        )
    }
    val at = due.minOfOrNull { it.second } ?: return null
    return ReminderBatch(at, due.filter { it.second == at }.map { it.first })
}
