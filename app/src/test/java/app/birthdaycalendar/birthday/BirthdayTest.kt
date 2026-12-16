package app.birthdaycalendar.birthday

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class BirthdayTest {

    @Test
    fun `next occurrence of a birthday later this year is this year`() {
        val birthday = Birthday(month = 3, day = 14)

        assertEquals(LocalDate.of(2026, 3, 14), birthday.nextOccurrence(today = LocalDate.of(2026, 1, 10)))
    }

    @Test
    fun `next occurrence of a birthday already passed this year is next year`() {
        val birthday = Birthday(month = 3, day = 14)

        assertEquals(LocalDate.of(2027, 3, 14), birthday.nextOccurrence(today = LocalDate.of(2026, 12, 10)))
    }

    @Test
    fun `a birthday falling today occurs today`() {
        val birthday = Birthday(month = 12, day = 10)

        assertEquals(LocalDate.of(2026, 12, 10), birthday.nextOccurrence(today = LocalDate.of(2026, 12, 10)))
    }

    @Test
    fun `a leap-day birthday is observed on Feb 28 in a common year`() {
        val birthday = Birthday(month = 2, day = 29)

        assertEquals(LocalDate.of(2027, 2, 28), birthday.nextOccurrence(today = LocalDate.of(2027, 1, 1)))
    }

    @Test
    fun `a leap-day birthday is observed on Feb 29 in a leap year`() {
        val birthday = Birthday(month = 2, day = 29)

        assertEquals(LocalDate.of(2028, 2, 29), birthday.nextOccurrence(today = LocalDate.of(2028, 1, 1)))
    }

    @Test
    fun `a leap-day birthday already observed on Feb 28 next occurs the following year`() {
        val birthday = Birthday(month = 2, day = 29)

        assertEquals(LocalDate.of(2028, 2, 29), birthday.nextOccurrence(today = LocalDate.of(2027, 3, 1)))
    }
}
