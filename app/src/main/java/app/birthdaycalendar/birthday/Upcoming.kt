package app.birthdaycalendar.birthday

import app.birthdaycalendar.friend.Friend
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** A Friend's next observed Birthday, as seen from a given day. */
data class UpcomingBirthday(
    val friend: Friend,
    val date: LocalDate,
    val daysUntil: Long,
    /** Null when the Friend's Birth Year is unknown. */
    val ageTurning: Int?,
)

/** Every Friend ordered by their next Birthday; today's Birthdays come first. */
fun upcoming(friends: List<Friend>, today: LocalDate): List<UpcomingBirthday> =
    friends
        .map { friend ->
            val date = friend.birthday.nextOccurrence(today)
            UpcomingBirthday(
                friend = friend,
                date = date,
                daysUntil = ChronoUnit.DAYS.between(today, date),
                ageTurning = friend.birthYear?.let { date.year - it },
            )
        }
        .sortedWith(compareBy({ it.date }, { it.friend.name }))

/** The Friends celebrated from [from] to [to] (at most a year apart), keyed by the date observed. */
fun birthdaysBetween(friends: List<Friend>, from: LocalDate, to: LocalDate): Map<LocalDate, List<Friend>> =
    friends
        .groupBy { it.birthday.nextOccurrence(from) }
        .filterKeys { !it.isAfter(to) }
        .mapValues { (_, list) -> list.sortedBy { it.name } }
