package app.birthdaycalendar.birthday

import java.time.LocalDate
import java.time.MonthDay

/** The day and month on which a Friend is celebrated each year. See GLOSSARY.md. */
data class Birthday(val month: Int, val day: Int) {

    /** The first date on or after [today] on which this Birthday is observed. */
    fun nextOccurrence(today: LocalDate): LocalDate {
        val thisYear = observedIn(today.year)
        return if (thisYear < today) observedIn(today.year + 1) else thisYear
    }

    /** False for dates no calendar has, such as Feb 30. Feb 29 is valid. */
    fun isValid(): Boolean = runCatching { MonthDay.of(month, day) }.isSuccess

    /** Leap-day Birthdays are observed on Feb 28 in common years ([MonthDay.atYear] does exactly that). */
    private fun observedIn(year: Int): LocalDate = MonthDay.of(month, day).atYear(year)
}
