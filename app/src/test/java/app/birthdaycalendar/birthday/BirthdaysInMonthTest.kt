package app.birthdaycalendar.birthday

import app.birthdaycalendar.friend.Friend
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class BirthdaysInMonthTest {

    private val leap = Friend(id = 1, name = "Leap", birthday = Birthday(2, 29))
    private val feb10 = Friend(id = 2, name = "Ten", birthday = Birthday(2, 10))
    private val march = Friend(id = 3, name = "March", birthday = Birthday(3, 1))
    private val all = listOf(leap, feb10, march)

    @Test
    fun `groups a month's birthdays by the date they are observed`() {
        val days = birthdaysBetween(all, LocalDate.of(2028, 2, 1), LocalDate.of(2028, 2, 29))

        assertEquals(mapOf(LocalDate.of(2028, 2, 10) to listOf(feb10), LocalDate.of(2028, 2, 29) to listOf(leap)), days)
    }

    @Test
    fun `a leap-day birthday shows on Feb 28 in a common year`() {
        val days = birthdaysBetween(all, LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 28))

        assertEquals(listOf(leap), days[LocalDate.of(2027, 2, 28)])
    }

    @Test
    fun `a range spanning two Gregorian months, like a Shamsi month, holds both`() {
        // Esfand 1405 runs from Feb 20 to Mar 20, 2027.
        val days = birthdaysBetween(all, LocalDate.of(2027, 2, 20), LocalDate.of(2027, 3, 20))

        assertEquals(setOf(LocalDate.of(2027, 2, 28), LocalDate.of(2027, 3, 1)), days.keys)
    }
}
