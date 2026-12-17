package app.birthdaycalendar.sync

import app.birthdaycalendar.birthday.Birthday
import app.birthdaycalendar.friend.Friend
import app.birthdaycalendar.friend.FriendField
import app.birthdaycalendar.friend.edited
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PlanSyncTest {

    @Test
    fun `the first sync adds every captured friend with reminders off`() {
        val sara = captured("1001", "Sara", month = 3, day = 14, year = 1992)

        val preview = planSync(current = emptyList(), captured = listOf(sara))

        assertEquals(listOf(sara), preview.newFriends)
        assertFalse(preview.isIncomplete)
        val added = preview.friendsAfterApply.single()
        assertEquals("1001", added.facebookId)
        assertEquals("Sara", added.name)
        assertEquals(Birthday(3, 14), added.birthday)
        assertEquals(1992, added.birthYear)
        assertEquals("https://www.facebook.com/user1001", added.profileLink)
        assertFalse(added.reminderOn)
    }

    @Test
    fun `a friend who renamed their username stays the same friend with the new link`() {
        val existing = fromFacebook(id = 7, facebookId = "1001", name = "Sara", month = 3, day = 14, reminderOn = true)
        val renamed = captured("1001", "Sara", month = 3, day = 14, link = "https://www.facebook.com/sara.new")

        val preview = planSync(current = listOf(existing), captured = listOf(renamed))

        assertEquals(emptyList<CapturedFriend>(), preview.newFriends)
        assertEquals(emptyList<FriendChange>(), preview.changes)
        val after = preview.friendsAfterApply.single()
        assertEquals(7L, after.id)
        assertEquals("https://www.facebook.com/sara.new", after.profileLink)
        assertEquals(true, after.reminderOn)
    }

    @Test
    fun `a birthday changed on Facebook is listed and applied`() {
        val existing = fromFacebook(id = 7, facebookId = "1001", name = "Sara", month = 3, day = 14)

        val preview = planSync(listOf(existing), listOf(captured("1001", "Sara", month = 3, day = 15, year = 1992)))

        val change = preview.changes.single()
        assertEquals(Birthday(3, 14), change.before.birthday)
        assertEquals(Birthday(3, 15), change.after.birthday)
        assertEquals(1992, change.after.birthYear)
        assertEquals(Birthday(3, 15), preview.friendsAfterApply.single().birthday)
    }

    @Test
    fun `an owner edit is never overwritten by a sync`() {
        val existing = fromFacebook(id = 7, facebookId = "1001", name = "Sara Jan", month = 3, day = 14)
            .copy(ownerEdits = setOf(FriendField.BIRTHDAY, FriendField.NAME))

        val preview = planSync(listOf(existing), listOf(captured("1001", "Sara", month = 3, day = 15, year = 1992)))

        val after = preview.friendsAfterApply.single()
        assertEquals(Birthday(3, 14), after.birthday)
        assertEquals("Sara Jan", after.name)
        assertEquals(1992, after.birthYear) // not edited by the owner, so Facebook may fill it
        assertEquals(listOf(after), preview.changes.map { it.after })
    }

    @Test
    fun `a friend missing from a complete sync is kept and marked as left facebook`() {
        val stays = (1..19).map { fromFacebook(id = it.toLong(), facebookId = "$it", name = "F$it", month = 3, day = it) }
        val leaver = fromFacebook(id = 99, facebookId = "99", name = "Leaver", month = 3, day = 28)
        val typedIn = Friend(id = 50, name = "Grandma", birthday = Birthday(3, 1))

        val preview = planSync(
            current = stays + leaver + typedIn,
            captured = stays.map { captured(it.facebookId!!, it.name, month = 3, day = it.birthday.day) },
        )

        assertFalse(preview.isIncomplete)
        assertEquals(listOf("Leaver"), preview.leftFacebook.map { it.name })
        val after = preview.friendsAfterApply.associateBy { it.name }
        assertEquals(true, after.getValue("Leaver").leftFacebook)
        assertEquals(Birthday(3, 28), after.getValue("Leaver").birthday)
        assertEquals(false, after.getValue("Grandma").leftFacebook)
        assertEquals(21, preview.friendsAfterApply.size)
    }

    @Test
    fun `a sync that finds nobody in a month that had friends is incomplete and marks nobody as left`() {
        val march = fromFacebook(id = 1, facebookId = "1", name = "March", month = 3, day = 14)
        val february = fromFacebook(id = 2, facebookId = "2", name = "February", month = 2, day = 10)
        val newcomer = captured("3", "Newcomer", month = 7, day = 1)

        val preview = planSync(
            current = listOf(march, february),
            captured = listOf(captured("1", "March", month = 3, day = 14), newcomer),
        )

        assertEquals(true, preview.isIncomplete)
        assertEquals(emptyList<Friend>(), preview.leftFacebook)
        assertEquals(listOf(newcomer), preview.newFriends)
        assertEquals(false, preview.friendsAfterApply.single { it.name == "February" }.leftFacebook)
    }

    @Test
    fun `a sync that finds noticeably fewer friends is incomplete`() {
        val current = (1..20).map { fromFacebook(id = it.toLong(), facebookId = "$it", name = "F$it", month = 3, day = it) }
        val capturedSeventeen = current.take(17).map { captured(it.facebookId!!, it.name, month = 3, day = it.birthday.day) }

        val preview = planSync(current, capturedSeventeen)

        assertEquals(true, preview.isIncomplete)
        assertEquals(emptyList<Friend>(), preview.leftFacebook)
    }

    @Test
    fun `a friend who left facebook and reappears is back`() {
        val returning = fromFacebook(id = 1, facebookId = "1", name = "Back", month = 3, day = 14).copy(leftFacebook = true)

        val preview = planSync(listOf(returning), listOf(captured("1", "Back", month = 3, day = 14)))

        assertEquals(listOf("Back"), preview.backOnFacebook.map { it.name })
        assertEquals(false, preview.friendsAfterApply.single().leftFacebook)
    }

    @Test
    fun `a birthday the owner fixed by hand survives the next sync`() {
        val fromFb = fromFacebook(id = 7, facebookId = "1001", name = "Sara", month = 3, day = 14)
        val fixed = fromFb.edited(name = "Sara", birthday = Birthday(4, 2), birthYear = null)

        val after = planSync(listOf(fixed), listOf(captured("1001", "Sara", month = 3, day = 14, year = 1990)))
            .friendsAfterApply.single()

        assertEquals(setOf(FriendField.BIRTHDAY), fixed.ownerEdits)
        assertEquals(Birthday(4, 2), after.birthday)
        assertEquals(1990, after.birthYear)
    }

    @Test
    fun `a sync keeps close friend and gift ideas, which only the owner sets`() {
        val existing = fromFacebook(id = 7, facebookId = "1001", name = "Sara", month = 3, day = 14)
            .copy(closeFriend = true, giftIdeas = "Tea set")

        val preview = planSync(listOf(existing), listOf(captured("1001", "Sara", month = 3, day = 15)))

        val after = preview.friendsAfterApply.single()
        assertEquals(true, after.closeFriend)
        assertEquals("Tea set", after.giftIdeas)
    }

    private fun captured(id: String, name: String, month: Int, day: Int, year: Int? = null, link: String? = null) =
        CapturedFriend(
            facebookId = id,
            name = name,
            profileLink = link ?: "https://www.facebook.com/user$id",
            photoUrl = "https://cdn.example/$id.jpg",
            birthday = Birthday(month, day),
            birthYear = year,
        )

    private fun fromFacebook(
        id: Long,
        facebookId: String,
        name: String,
        month: Int,
        day: Int,
        reminderOn: Boolean = false,
    ) = Friend(
        id = id,
        name = name,
        birthday = Birthday(month, day),
        reminderOn = reminderOn,
        facebookId = facebookId,
        profileLink = "https://www.facebook.com/user$facebookId",
    )
}
