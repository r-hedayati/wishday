package app.birthdaycalendar.storage

import app.birthdaycalendar.backup.BackupContent
import app.birthdaycalendar.backup.decodeFriends
import app.birthdaycalendar.backup.decodeSettings
import app.birthdaycalendar.backup.encodeFriends
import app.birthdaycalendar.backup.encodeSettings
import app.birthdaycalendar.friend.Friend
import app.birthdaycalendar.settings.Settings
import java.io.File
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class AppData(
    val friends: List<Friend> = emptyList(),
    val settings: Settings = Settings(),
    /** Bumped whenever a photo file changes, so screens and the widget redraw photos. */
    val photoVersion: Int = 0,
)

/**
 * The app's on-device data: friends.json, settings.json and photos/ inside [dir].
 * Uses the Backup File's JSON, so a Backup File is simply these files zipped.
 * Photo files are named "<friend id>-own.jpg" (picked by the owner), "-facebook.jpg" or "-contact.jpg".
 */
class FriendStore(private val dir: File) {

    private val friendsFile = File(dir, "friends.json")
    private val settingsFile = File(dir, "settings.json")
    private val photosDir = File(dir, "photos")
    private val writeLock = Mutex()

    private val _data = MutableStateFlow(load())
    val data: StateFlow<AppData> = _data.asStateFlow()

    /** The Friend Photo to show: the owner's pick, else Facebook's, else the Contact's, else null (initials). */
    fun photoFile(friend: Friend): File? =
        listOf("own", "facebook", "contact").map { File(photosDir, "${friend.id}-$it.jpg") }.firstOrNull { it.isFile }

    /** Replaces everything with the contents of a Backup File. */
    suspend fun restore(content: BackupContent) = writeLock.withLock {
        withContext(Dispatchers.IO) {
            photosDir.deleteRecursively()
            photosDir.mkdirs()
            content.photos.forEach { (name, bytes) -> File(photosDir, File(name).name).writeBytes(bytes) }
            writeAtomically(settingsFile, encodeSettings(content.settings))
            writeAtomically(friendsFile, encodeFriends(content.friends))
        }
        _data.value = AppData(content.friends, content.settings, _data.value.photoVersion + 1)
    }

    /** Saves one Friend, matched by id. */
    suspend fun updateFriend(friend: Friend) = save { it.copy(friends = it.friends.map { f -> if (f.id == friend.id) friend else f }) }

    /** Adds a Friend typed in by hand and returns their new id. */
    suspend fun addFriend(friend: Friend): Long {
        var id = 0L
        save { data ->
            id = (data.friends.maxOfOrNull { it.id } ?: 0L) + 1
            data.copy(friends = data.friends + friend.copy(id = id))
        }
        return id
    }

    /** Adds Friends from a Contacts Import, each with its Contact photo if there is one. */
    /** Adds Friends with their Contact photos; returns their new ids, in order. */
    suspend fun addFromContacts(friends: List<Pair<Friend, ByteArray?>>): List<Long> = writeLock.withLock {
        var nextId = (_data.value.friends.maxOfOrNull { it.id } ?: 0L) + 1
        val added = friends.map { (f, photo) -> f.copy(id = nextId++) to photo }
        val next = _data.value.copy(
            friends = _data.value.friends + added.map { it.first },
            photoVersion = _data.value.photoVersion + 1,
        )
        withContext(Dispatchers.IO) {
            photosDir.mkdirs()
            added.forEach { (f, photo) -> photo?.let { File(photosDir, "${f.id}-contact.jpg").writeBytes(it) } }
            writeAtomically(friendsFile, encodeFriends(next.friends))
        }
        _data.value = next
        added.map { it.first.id }
    }

    suspend fun deleteFriend(id: Long) {
        save { it.copy(friends = it.friends.filterNot { f -> f.id == id }) }
        withContext(Dispatchers.IO) { photosDir.listFiles { f -> f.name.startsWith("$id-") }?.forEach { it.delete() } }
    }

    /** Saves the owner's own pick as the Friend Photo, or removes it when [jpeg] is null. */
    suspend fun setOwnPhoto(id: Long, jpeg: ByteArray?) {
        withContext(Dispatchers.IO) {
            val file = File(photosDir, "$id-own.jpg")
            if (jpeg == null) file.delete() else { photosDir.mkdirs(); file.writeBytes(jpeg) }
        }
        save { it.copy(photoVersion = it.photoVersion + 1) }
    }

    fun hasOwnPhoto(id: Long) = File(photosDir, "$id-own.jpg").isFile

    suspend fun setAllReminders(on: Boolean) = save { it.copy(friends = it.friends.map { f -> f.copy(reminderOn = on) }) }

    /** Makes exactly [ids] the Close Friends, in one write. Gift Ideas are kept even when someone is unstarred. */
    suspend fun setCloseFriends(ids: Set<Long>) =
        save { it.copy(friends = it.friends.map { f -> f.copy(closeFriend = f.id in ids) }) }

    suspend fun updateSettings(settings: Settings) = save { it.copy(settings = settings) }

    /**
     * Applies a Sync Preview: saves [friends] (new ones still have id 0 and get one here),
     * writes downloaded Facebook photos (keyed by Facebook ID) and records when the sync happened.
     */
    suspend fun applySync(friends: List<Friend>, photosByFacebookId: Map<String, ByteArray>, at: Instant) =
        writeLock.withLock {
            var nextId = (friends.maxOfOrNull { it.id } ?: 0L) + 1
            val saved = friends.map { if (it.id == 0L) it.copy(id = nextId++) else it }
            val next = _data.value.copy(
                friends = saved,
                settings = _data.value.settings.copy(lastFacebookSync = at),
                photoVersion = _data.value.photoVersion + 1,
            )
            withContext(Dispatchers.IO) {
                photosDir.mkdirs()
                saved.forEach { f ->
                    f.facebookId?.let(photosByFacebookId::get)?.let { File(photosDir, "${f.id}-facebook.jpg").writeBytes(it) }
                }
                writeAtomically(settingsFile, encodeSettings(next.settings))
                writeAtomically(friendsFile, encodeFriends(next.friends))
            }
            _data.value = next
        }

    private suspend fun save(change: (AppData) -> AppData) = writeLock.withLock {
        val next = change(_data.value)
        withContext(Dispatchers.IO) {
            writeAtomically(settingsFile, encodeSettings(next.settings))
            writeAtomically(friendsFile, encodeFriends(next.friends))
        }
        _data.value = next
    }

    suspend fun backupContent(): BackupContent = withContext(Dispatchers.IO) {
        val photos = photosDir.listFiles().orEmpty().filter { it.isFile }.associate { it.name to it.readBytes() }
        BackupContent(_data.value.friends, _data.value.settings, photos)
    }

    private fun load(): AppData = AppData(
        friends = if (friendsFile.isFile) decodeFriends(friendsFile.readText()) else emptyList(),
        settings = if (settingsFile.isFile) decodeSettings(settingsFile.readText()) else Settings(),
    )

    /** Write to a temp file then rename, so a crash mid-write never leaves a half-written file. */
    private fun writeAtomically(target: File, text: String) {
        dir.mkdirs()
        val tmp = File(dir, "${target.name}.tmp")
        tmp.writeText(text)
        check(tmp.renameTo(target)) { "Could not save ${target.name}" }
    }
}
