package app.birthdaycalendar.contacts

import app.birthdaycalendar.birthday.Birthday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContactDateTest {

    @Test
    fun `reads a full date`() {
        assertEquals(Birthday(3, 14) to 1992, parseContactDate("1992-03-14"))
    }

    @Test
    fun `reads a date without a year`() {
        assertEquals(Birthday(2, 29) to null, parseContactDate("--02-29"))
    }

    @Test
    fun `reads a full date with a time part`() {
        assertEquals(Birthday(12, 1) to 1980, parseContactDate("1980-12-01T00:00:00Z"))
    }

    @Test
    fun `rejects text that is not a date`() {
        assertNull(parseContactDate("next tuesday"))
        assertNull(parseContactDate("1990-02-30"))
    }
}
