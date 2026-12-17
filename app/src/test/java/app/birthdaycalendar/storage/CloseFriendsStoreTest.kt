package app.birthdaycalendar.storage

import app.birthdaycalendar.birthday.Birthday
import app.birthdaycalendar.friend.Friend
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CloseFriendsStoreTest {
    @get:Rule val dir = TemporaryFolder()

    @Test
    fun `choosing Close Friends stars exactly those chosen, keeps gift ideas, and is saved`() = runBlocking {
        val store = FriendStore(dir.root)
        store.addFriend(Friend(id = 0, name = "Sara", birthday = Birthday(3, 14)))
        store.addFriend(Friend(id = 0, name = "Omid", birthday = Birthday(5, 1)))
        val (sara, omid) = store.data.value.friends
        store.updateFriend(omid.copy(closeFriend = true, giftIdeas = "Tea set", reminderOn = false))

        store.setCloseFriends(setOf(sara.id))

        val reopened = FriendStore(dir.root).data.value.friends.associateBy { it.name }
        assertEquals(true, reopened.getValue("Sara").closeFriend)
        assertEquals(false, reopened.getValue("Omid").closeFriend)
        assertEquals("Tea set", reopened.getValue("Omid").giftIdeas)
        assertEquals(false, reopened.getValue("Sara").reminderOn) // starring never turns on the Reminder
    }
}
