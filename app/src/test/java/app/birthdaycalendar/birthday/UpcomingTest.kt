package app.birthdaycalendar.birthday

import app.birthdaycalendar.friend.Friend
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class UpcomingTest {

    private val today = LocalDate.of(2026, 12, 10)

    @Test
    fun `lists friends by next birthday with today first and next year after`() {
        val sara = friend("Sara", month = 3, day = 14)
        val omid = friend("Omid", month = 12, day = 10)
        val lena = friend("Lena", month = 1, day = 5)

        val result = upcoming(listOf(sara, omid, lena), today)

        assertEquals(listOf("Omid", "Lena", "Sara"), result.map { it.friend.name })
        assertEquals(listOf(0L, 26L, 94L), result.map { it.daysUntil })
        assertEquals(LocalDate.of(2027, 1, 5), result[1].date)
    }

    @Test
    fun `states the age a friend is turning only when the birth year is known`() {
        val withYear = friend("Sara", month = 3, day = 14, birthYear = 1992)
        val withoutYear = friend("Lena", month = 1, day = 5)

        val result = upcoming(listOf(withYear, withoutYear), today).associate { it.friend.name to it.ageTurning }

        assertEquals(35, result["Sara"])
        assertEquals(null, result["Lena"])
    }

    private fun friend(name: String, month: Int, day: Int, birthYear: Int? = null) =
        Friend(id = name.hashCode().toLong(), name = name, birthday = Birthday(month, day), birthYear = birthYear)
}
