package app.birthdaycalendar.birthday

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

/** Reference dates: Nowruz and leap-year ends from the official Iranian calendar. */
class ShamsiTest {

    @Test
    fun `converts Gregorian dates to Shamsi`() {
        assertEquals(ShamsiDate(1403, 1, 1), LocalDate.of(2024, 3, 20).toShamsi())
        assertEquals(ShamsiDate(1404, 1, 1), LocalDate.of(2025, 3, 21).toShamsi())
        assertEquals(ShamsiDate(1403, 12, 30), LocalDate.of(2025, 3, 20).toShamsi())
        assertEquals(ShamsiDate(1399, 12, 30), LocalDate.of(2021, 3, 20).toShamsi())
        assertEquals(ShamsiDate(1405, 9, 25), LocalDate.of(2026, 12, 16).toShamsi())
        assertEquals(ShamsiDate(1370, 12, 24), LocalDate.of(1992, 3, 14).toShamsi())
    }

    @Test
    fun `converts Shamsi dates back to Gregorian`() {
        assertEquals(LocalDate.of(2026, 3, 21), ShamsiDate(1405, 1, 1).toLocalDate())
        assertEquals(LocalDate.of(2026, 12, 16), ShamsiDate(1405, 9, 25).toLocalDate())
    }

    @Test
    fun `every day of several years survives a round trip`() {
        var date = LocalDate.of(1990, 1, 1)
        while (date.year < 2031) {
            assertEquals(date, date.toShamsi().toLocalDate())
            date = date.plusDays(1)
        }
    }

    @Test
    fun `knows month lengths including leap Esfand`() {
        assertEquals(31, shamsiMonthLength(1405, 1))
        assertEquals(30, shamsiMonthLength(1405, 7))
        assertEquals(30, shamsiMonthLength(1403, 12))
        assertEquals(29, shamsiMonthLength(1404, 12))
    }

    @Test
    fun `writes dates in Persian script as a right-to-left unit, so day, month and year keep their order`() {
        // U+2067 RIGHT-TO-LEFT ISOLATE ... U+2069 POP DIRECTIONAL ISOLATE: without them, Persian digits
        // next to Persian words inside English text get reordered to "۲۵ ۱۴۰۵ آذر".
        assertEquals("\u2067۲۵ آذر ۱۴۰۵\u2069", ShamsiDate(1405, 9, 25).persian())
        assertEquals("\u2067۱ فروردین\u2069", ShamsiDate(1405, 1, 1).persian(withYear = false))
        assertEquals("\u2067چهارشنبه ۲۵ آذر ۱۴۰۵\u2069", ShamsiDate(1405, 9, 25).persianWithWeekday())
        assertEquals("\u2067آذر ۱۴۰۵\u2069", shamsiMonthTitle(1405, 9))
    }
}
