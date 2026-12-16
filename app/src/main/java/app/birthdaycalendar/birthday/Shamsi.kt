package app.birthdaycalendar.birthday

import java.time.LocalDate

/**
 * A date in the Hijri Shamsi (Solar Hijri) calendar. Display only: Birthdays stay Gregorian
 * (see docs/adr/0002). Conversion follows the jalaali-js algorithm (Borkowski's leap-year
 * breaks), valid for Shamsi years -61 to 3177.
 */
data class ShamsiDate(val year: Int, val month: Int, val day: Int)

private val BREAKS = intArrayOf(
    -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178,
)

/** Gregorian year holding Farvardin 1, the March day of Nowruz, and whether Esfand has 30 days. */
private class YearInfo(val gregorianYear: Int, val nowruzMarchDay: Int, val leap: Boolean)

private fun yearInfo(jy: Int): YearInfo {
    require(jy >= BREAKS.first() && jy < BREAKS.last()) { "Shamsi year $jy out of range" }
    val gy = jy + 621
    var leapJ = -14
    var jp = BREAKS[0]
    var jump = 0
    for (i in 1 until BREAKS.size) {
        val jm = BREAKS[i]
        jump = jm - jp
        if (jy < jm) break
        leapJ += jump / 33 * 8 + jump % 33 / 4
        jp = jm
    }
    var n = jy - jp
    leapJ += n / 33 * 8 + (n % 33 + 3) / 4
    if (jump % 33 == 4 && jump - n == 4) leapJ += 1
    val leapG = gy / 4 - (gy / 100 + 1) * 3 / 4 - 150
    val march = 20 + leapJ - leapG
    if (jump - n < 6) n = n - jump + (jump + 4) / 33 * 33
    var leap = ((n + 1) % 33 - 1) % 4
    if (leap == -1) leap = 4
    return YearInfo(gy, march, leap == 0)
}

fun isShamsiLeap(year: Int): Boolean = yearInfo(year).leap

fun shamsiMonthLength(year: Int, month: Int): Int = when {
    month <= 6 -> 31
    month <= 11 -> 30
    isShamsiLeap(year) -> 30
    else -> 29
}

fun ShamsiDate.toLocalDate(): LocalDate {
    val info = yearInfo(year)
    val nowruz = LocalDate.of(info.gregorianYear, 3, info.nowruzMarchDay)
    val dayOfYear = if (month <= 7) (month - 1) * 31 else 6 * 31 + (month - 7) * 30
    return nowruz.plusDays((dayOfYear + day - 1).toLong())
}

fun LocalDate.toShamsi(): ShamsiDate {
    var jy = year - 621
    var nowruz = ShamsiDate(jy, 1, 1).toLocalDate()
    if (isBefore(nowruz)) {
        jy -= 1
        nowruz = ShamsiDate(jy, 1, 1).toLocalDate()
    }
    val k = (toEpochDay() - nowruz.toEpochDay()).toInt()
    return if (k < 186) ShamsiDate(jy, 1 + k / 31, k % 31 + 1)
    else ShamsiDate(jy, 7 + (k - 186) / 30, (k - 186) % 30 + 1)
}

private val MONTHS = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند",
)

fun persianDigits(n: Int): String = n.toString().map { if (it.isDigit()) '۰' + (it - '0') else it }.joinToString("")

fun shamsiMonthName(month: Int): String = MONTHS[month - 1]

private val WEEKDAYS = listOf("دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه", "شنبه", "یکشنبه")

/** Full Persian weekday name, e.g. چهارشنبه for Wednesday. */
fun persianWeekday(day: java.time.DayOfWeek): String = WEEKDAYS[day.value - 1]

/**
 * Wraps Persian text so it is laid out right to left as one unit even inside English text;
 * otherwise the year can jump in front of the month ("۲۵ ۱۴۰۵ آذر").
 */
fun rtl(text: String): String = "\u2067$text\u2069"

/** E.g. "۲۵ آذر ۱۴۰۵", or "۲۵ آذر" without the year. */
fun ShamsiDate.persian(withYear: Boolean = true): String =
    rtl("${persianDigits(day)} ${shamsiMonthName(month)}" + if (withYear) " ${persianDigits(year)}" else "")

/** E.g. "چهارشنبه ۲۵ آذر ۱۴۰۵". */
fun ShamsiDate.persianWithWeekday(): String =
    rtl("${persianWeekday(toLocalDate().dayOfWeek)} ${persianDigits(day)} ${shamsiMonthName(month)} ${persianDigits(year)}")

/** E.g. "آذر ۱۴۰۵". */
fun shamsiMonthTitle(year: Int, month: Int): String = rtl("${shamsiMonthName(month)} ${persianDigits(year)}")
