package app.birthdaycalendar.backup

import app.birthdaycalendar.birthday.Birthday
import app.birthdaycalendar.friend.Friend
import app.birthdaycalendar.friend.FriendField
import app.birthdaycalendar.settings.CalendarSystem
import app.birthdaycalendar.settings.Settings
import app.birthdaycalendar.settings.SyncSchedule
import app.birthdaycalendar.settings.WidgetTheme
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.time.LocalTime
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Everything a Backup File holds. Photos are opaque files keyed by name. See GLOSSARY.md. */
data class BackupContent(
    val friends: List<Friend>,
    val settings: Settings,
    val photos: Map<String, ByteArray>,
)

/**
 * Layout (deliberately unencrypted, readable by any zip tool):
 *   friends.json   settings.json   photos/<name>
 */
fun writeBackup(out: OutputStream, content: BackupContent) {
    ZipOutputStream(out).use { zip ->
        zip.entry(FRIENDS, encodeFriends(content.friends).encodeToByteArray())
        zip.entry(SETTINGS, encodeSettings(content.settings).encodeToByteArray())
        content.photos.forEach { (name, bytes) -> zip.entry(PHOTOS + name, bytes) }
    }
}

fun readBackup(input: InputStream): BackupContent {
    val entries = LinkedHashMap<String, ByteArray>()
    ZipInputStream(input).use { zip ->
        generateSequence { zip.nextEntry }.forEach { entries[it.name] = zip.readBytes() }
    }
    return BackupContent(
        friends = decodeFriends(entries.getValue(FRIENDS).decodeToString()),
        settings = decodeSettings(entries.getValue(SETTINGS).decodeToString()),
        photos = entries.filterKeys { it.startsWith(PHOTOS) }.mapKeys { it.key.removePrefix(PHOTOS) },
    )
}

/** The same JSON is the app's own on-device storage, so the two can never drift apart. */
internal fun encodeFriends(friends: List<Friend>): String =
    json.encodeToString(BackupFriends(FORMAT, friends.map(::toDto)))

internal fun decodeFriends(text: String): List<Friend> {
    val file = json.decodeFromString<BackupFriends>(text)
    require(file.format == FORMAT) { "Unsupported backup format ${file.format}" }
    return file.friends.map(::fromDto)
}

internal fun encodeSettings(settings: Settings): String = json.encodeToString(toDto(settings))

internal fun decodeSettings(text: String): Settings = fromDto(json.decodeFromString<SettingsDto>(text))

private const val FORMAT = 1
private const val FRIENDS = "friends.json"
private const val SETTINGS = "settings.json"
private const val PHOTOS = "photos/"

private val json = Json {
    prettyPrint = true
    encodeDefaults = true
    ignoreUnknownKeys = true
}

private fun ZipOutputStream.entry(name: String, bytes: ByteArray) {
    putNextEntry(ZipEntry(name))
    write(bytes)
    closeEntry()
}

// The file format is defined here, separately from the domain classes, so it stays stable.

@Serializable
private data class BackupFriends(val format: Int, val friends: List<FriendDto>)

@Serializable
private data class FriendDto(
    val id: Long,
    val name: String,
    val month: Int,
    val day: Int,
    val birthYear: Int? = null,
    val reminderOn: Boolean = false,
    val personalReminderTime: String? = null,
    val facebookId: String? = null,
    val profileLink: String? = null,
    val facebookPhotoUrl: String? = null,
    val leftFacebook: Boolean = false,
    val ownerEdits: List<String> = emptyList(),
    val closeFriend: Boolean = false,
    val giftIdeas: String = "",
)

@Serializable
private data class SettingsDto(
    val defaultReminderTime: String,
    val syncSchedule: String,
    val lastFacebookSync: String? = null,
    val widgetTheme: String? = null,
    val calendar: String? = null,
)

private fun toDto(f: Friend) = FriendDto(
    id = f.id,
    name = f.name,
    month = f.birthday.month,
    day = f.birthday.day,
    birthYear = f.birthYear,
    reminderOn = f.reminderOn,
    personalReminderTime = f.personalReminderTime?.toString(),
    facebookId = f.facebookId,
    profileLink = f.profileLink,
    facebookPhotoUrl = f.facebookPhotoUrl,
    leftFacebook = f.leftFacebook,
    ownerEdits = f.ownerEdits.map { it.name }.sorted(),
    closeFriend = f.closeFriend,
    giftIdeas = f.giftIdeas,
)

private fun fromDto(d: FriendDto) = Friend(
    id = d.id,
    name = d.name,
    birthday = Birthday(d.month, d.day),
    birthYear = d.birthYear,
    reminderOn = d.reminderOn,
    personalReminderTime = d.personalReminderTime?.let(LocalTime::parse),
    facebookId = d.facebookId,
    profileLink = d.profileLink,
    facebookPhotoUrl = d.facebookPhotoUrl,
    leftFacebook = d.leftFacebook,
    ownerEdits = d.ownerEdits.mapNotNull { name -> FriendField.entries.find { it.name == name } }.toSet(),
    closeFriend = d.closeFriend,
    giftIdeas = d.giftIdeas,
)

private fun toDto(s: Settings) =
    SettingsDto(s.defaultReminderTime.toString(), s.syncSchedule.name, s.lastFacebookSync?.toString(), s.widgetTheme.name, s.calendar.name)

private fun fromDto(d: SettingsDto) = Settings(
    defaultReminderTime = LocalTime.parse(d.defaultReminderTime),
    syncSchedule = SyncSchedule.entries.find { it.name == d.syncSchedule } ?: SyncSchedule.MONTHLY,
    lastFacebookSync = d.lastFacebookSync?.let(Instant::parse),
    widgetTheme = WidgetTheme.entries.find { it.name == d.widgetTheme } ?: WidgetTheme.WALLPAPER,
    calendar = CalendarSystem.entries.find { it.name == d.calendar } ?: CalendarSystem.GREGORIAN,
)
