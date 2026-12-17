package app.birthdaycalendar.contacts

import app.birthdaycalendar.birthday.Birthday
import app.birthdaycalendar.friend.Friend
import org.junit.Assert.assertEquals
import org.junit.Test

class ContactsImportPlanTest {
    private val friends = listOf(Friend(id = 1, name = "Sara Ahmadi", birthday = Birthday(3, 14)))

    @Test
    fun `contacts with a birthday are offered, possible duplicates included`() {
        val plan = planContactsImport(
            listOf(
                PhoneContact(10, "Omid Karimi", Birthday(5, 1), null),
                PhoneContact(11, "sara  ahmadi", Birthday(3, 14), 1990),
            ),
            friends,
        )
        assertEquals(listOf(10L, 11L), plan.withBirthday.map { it.contactId })
        assertEquals(emptyList<PhoneContact>(), plan.withoutBirthday)
    }

    @Test
    fun `contacts without a birthday are offered only if they aren't already in the app, sorted by name`() {
        val plan = planContactsImport(
            listOf(
                PhoneContact(20, "Zahra Nouri", null, null),
                PhoneContact(21, "Sára Ahmadi", null, null), // already a Friend: left out
                PhoneContact(22, "Ali Rezaei", null, null),
            ),
            friends,
        )
        assertEquals(listOf("Ali Rezaei", "Zahra Nouri"), plan.withoutBirthday.map { it.name })
        assertEquals(emptyList<PhoneContact>(), plan.withBirthday)
    }
}
