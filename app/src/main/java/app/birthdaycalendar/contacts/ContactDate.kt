package app.birthdaycalendar.contacts

import app.birthdaycalendar.birthday.Birthday

private val CONTACT_DATE = Regex("""^(\d{4}|-)-(\d{1,2})-(\d{1,2})""")

/** Android Contacts store birthdays as "YYYY-MM-DD" or, without a year, "--MM-DD". */
fun parseContactDate(text: String): Pair<Birthday, Int?>? {
    val m = CONTACT_DATE.find(text.trim()) ?: return null
    val birthday = Birthday(m.groupValues[2].toInt(), m.groupValues[3].toInt()).takeIf { it.isValid() } ?: return null
    return birthday to m.groupValues[1].toIntOrNull()
}
