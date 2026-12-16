package app.birthdaycalendar.contacts

import android.content.ContentUris
import android.content.Context
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Event
import app.birthdaycalendar.birthday.Birthday

/** A phone Contact that has a birthday. See "Contact" in GLOSSARY.md. */
data class ContactBirthday(val contactId: Long, val name: String, val birthday: Birthday, val birthYear: Int?)

/** Every Contact with a readable birthday, one entry per Contact. Needs READ_CONTACTS. */
fun readContactBirthdays(context: Context): List<ContactBirthday> {
    val found = LinkedHashMap<Long, ContactBirthday>()
    context.contentResolver.query(
        ContactsContract.Data.CONTENT_URI,
        arrayOf(Event.CONTACT_ID, ContactsContract.Data.DISPLAY_NAME, Event.START_DATE),
        "${ContactsContract.Data.MIMETYPE} = ? AND ${Event.TYPE} = ?",
        arrayOf(Event.CONTENT_ITEM_TYPE, Event.TYPE_BIRTHDAY.toString()),
        "${ContactsContract.Data.DISPLAY_NAME} ASC",
    )?.use { c ->
        while (c.moveToNext()) {
            val id = c.getLong(0)
            val name = c.getString(1)?.takeIf { it.isNotBlank() } ?: continue
            val (birthday, year) = c.getString(2)?.let(::parseContactDate) ?: continue
            found.putIfAbsent(id, ContactBirthday(id, name, birthday, year))
        }
    }
    return found.values.toList()
}

fun readContactPhoto(context: Context, contactId: Long): ByteArray? {
    val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId)
    return ContactsContract.Contacts.openContactPhotoInputStream(context.contentResolver, uri, true)
        ?.use { it.readBytes() }
}

/** Names compared loosely (case, accents and spacing ignored) to flag possible duplicates. */
fun sameName(a: String, b: String): Boolean = normalise(a) == normalise(b)

private fun normalise(name: String) =
    java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}"), "")
        .lowercase()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .joinToString(" ")
