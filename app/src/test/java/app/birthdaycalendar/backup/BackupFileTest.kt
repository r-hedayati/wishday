package app.birthdaycalendar.backup

import app.birthdaycalendar.birthday.Birthday
import app.birthdaycalendar.friend.Friend
import app.birthdaycalendar.friend.FriendField
import app.birthdaycalendar.settings.CalendarSystem
import app.birthdaycalendar.settings.Settings
import app.birthdaycalendar.settings.SyncSchedule
import app.birthdaycalendar.settings.WidgetTheme
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.LocalTime
import java.util.zip.ZipInputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupFileTest {

    private val content = BackupContent(
        friends = listOf(
            Friend(
                id = 7,
                name = "Sara",
                birthday = Birthday(2, 29),
                birthYear = 1992,
                reminderOn = true,
                personalReminderTime = LocalTime.of(0, 1),
                facebookId = "1001",
                profileLink = "https://www.facebook.com/sara",
                facebookPhotoUrl = "https://cdn.example/sara.jpg",
                leftFacebook = true,
                ownerEdits = setOf(FriendField.NAME),
                closeFriend = true,
                giftIdeas = "Poetry book\nThat blue scarf",
            ),
            Friend(id = 8, name = "Grandma", birthday = Birthday(12, 1)),
        ),
        settings = Settings(
            defaultReminderTime = LocalTime.of(9, 30),
            syncSchedule = SyncSchedule.EVERY_3_MONTHS,
            lastFacebookSync = Instant.parse("2026-12-14T23:00:00Z"),
            widgetTheme = WidgetTheme.ROSE,
            calendar = CalendarSystem.SHAMSI,
        ),
        photos = mapOf("7-facebook.jpg" to byteArrayOf(1, 2, 3), "8-own.jpg" to byteArrayOf(4, 5)),
    )

    @Test
    fun `restoring a backup gives back the same friends, settings and photos`() {
        val restored = readBackup(ByteArrayInputStream(written()))

        assertEquals(content.friends, restored.friends)
        assertEquals(content.settings, restored.settings)
        assertEquals(content.photos.keys, restored.photos.keys)
        content.photos.forEach { (name, bytes) -> assertArrayEquals(bytes, restored.photos.getValue(name)) }
    }

    @Test
    fun `the backup is a plain zip whose friends list any tool can read`() {
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(written())).use { zip ->
            generateSequence { zip.nextEntry }.forEach { entries[it.name] = zip.readBytes() }
        }

        val friendsJson = entries.getValue("friends.json").decodeToString()
        assertTrue(friendsJson.contains("\"name\": \"Grandma\""))
        assertTrue("photos/8-own.jpg" in entries)
    }

    private fun written(): ByteArray = ByteArrayOutputStream().also { writeBackup(it, content) }.toByteArray()
}
