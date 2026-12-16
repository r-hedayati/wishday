package app.birthdaycalendar.reminders

import app.birthdaycalendar.friend.Friend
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

/** The Friends whose Reminders fire together at [at]. */
data class ReminderBatch(val at: ZonedDateTime, val friends: List<Friend>)

/**
 * The earliest Reminder strictly after [after], with every Friend due at that same moment.
 * The app keeps a single alarm set for this batch, then asks again after it fires.
 */
fun nextReminderBatch(friends: List<Friend>, defaultTime: LocalTime, after: ZonedDateTime): ReminderBatch? {
    val due = friends.mapNotNull { f -> nextReminderAt(f, defaultTime, after)?.let { f to it } }
    val at = due.minOfOrNull { it.second } ?: return null
    return ReminderBatch(at, due.filter { it.second == at }.map { it.first })
}
