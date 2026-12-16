package app.birthdaycalendar.sync

import app.birthdaycalendar.birthday.Birthday
import org.junit.Assert.assertEquals
import org.junit.Test

/** Sample data is made up; its shape follows what Facebook's birthdays page loads. */
class ParseCaptureTest {

    @Test
    fun `finds a friend nested anywhere in the page data`() {
        val raw = """
            {"data":{"viewer":{"all_friends_by_birthday_month":{"edges":[{"node":{"friends":{"edges":[
              {"node":{"id":"1001","name":"Sara Example","profile_url":"https://www.facebook.com/sara.example",
                       "profile_picture":{"uri":"https://cdn.example/sara.jpg"},
                       "birthdate":{"day":14,"month":3,"year":1992}}}
            ]}}}]}}}}
        """.trimIndent()

        assertEquals(
            listOf(
                CapturedFriend(
                    facebookId = "1001",
                    name = "Sara Example",
                    profileLink = "https://www.facebook.com/sara.example",
                    photoUrl = "https://cdn.example/sara.jpg",
                    birthday = Birthday(3, 14),
                    birthYear = 1992,
                ),
            ),
            parseCapture(listOf(raw)),
        )
    }

    @Test
    fun `reads prefixed multi-document responses and tolerates missing years and broken lines`() {
        val raw = "for (;;);" + """
            {"data":{"node":{"id":"2002","name":"Lena","birthdate":{"day":5,"month":1}}}}
            {"data":{"node":{"id":"3003","name":"Omid","birthdate":"02/29"}}}
            {"data":{"truncated":
            {"extensions":{"is_final":true}}
        """.trimIndent()

        val result = parseCapture(listOf(raw)).associateBy { it.facebookId }

        assertEquals(Birthday(1, 5), result.getValue("2002").birthday)
        assertEquals(null, result.getValue("2002").birthYear)
        assertEquals(Birthday(2, 29), result.getValue("3003").birthday)
        assertEquals(2, result.size)
    }

    @Test
    fun `a friend seen in several responses is listed once and a record without an id is skipped`() {
        val first = """{"node":{"id":"1001","name":"Sara","birthdate":{"day":14,"month":3}}}"""
        val second = """{"node":{"id":"1001","name":"Sara","birthdate":{"day":14,"month":3}}}"""
        val noId = """{"node":{"name":"Ghost","birthdate":{"day":1,"month":1}}}"""

        assertEquals(listOf("1001"), parseCapture(listOf(first, second, noId)).map { it.facebookId })
    }

    @Test
    fun `a record with an impossible date is skipped`() {
        val raw = """[
            {"id":"1","name":"Bad","birthdate":{"day":30,"month":2}},
            {"id":"2","name":"Good","birthdate":{"day":29,"month":2}}
        ]"""

        assertEquals(listOf("2"), parseCapture(listOf(raw)).map { it.facebookId })
    }
}
