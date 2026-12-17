package app.birthdaycalendar.friend

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FriendSearchTest {
    @Test fun `an empty search matches everyone`() = assertTrue(matchesSearch("Sara Ahmadi", "  "))

    @Test fun `case and spacing don't matter`() {
        assertTrue(matchesSearch("Sara Ahmadi", "sara"))
        assertTrue(matchesSearch("Sara Ahmadi", " AHM "))
    }

    @Test fun `every word must appear, in any order`() {
        assertTrue(matchesSearch("Sara Ahmadi", "ahm sa"))
        assertFalse(matchesSearch("Sara Ahmadi", "sara k"))
    }

    @Test fun `accents are ignored`() {
        assertTrue(matchesSearch("Zoë Müller", "zoe muller"))
        assertTrue(matchesSearch("Zoe Muller", "zoë"))
    }

    @Test fun `Persian names match whichever form of ye and kaf is typed`() {
        assertTrue(matchesSearch("علی کریمی", "علي"))   // Arabic ye typed
        assertTrue(matchesSearch("علی كريمي", "کریمی")) // name saved with Arabic letters
    }
}
