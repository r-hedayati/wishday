package app.birthdaycalendar.contacts

import android.content.ContentUris
import android.content.Context
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Event
import app.birthdaycalendar.birthday.Birthday
import app.birthdaycalendar.friend.Friend

/** A phone Contact, with its birthday if one is saved. See "Contact" in GLOSSARY.md. */
data class PhoneContact(val contactId: Long, val name: String, val birthday: Birthday?, val birthYear: Int?)

/** What a Contacts Import offers. */
data class ContactsImportPlan(
    /** Ready to add as they are. Possible duplicates are included; the screen leaves them unticked. */
    val withBirthday: List<PhoneContact>,
    /** Not already in the app; the owner types each one's Birthday when adding them. */
    val withoutBirthday: List<PhoneContact>,
)

fun planContactsImport(contacts: List<PhoneContact>, friends: List<Friend>): ContactsImportPlan {
    val (withBirthday, withoutBirthday) = contacts.partition { it.birthday != null }
    return ContactsImportPlan(
        withBirthday = withBirthday,
        withoutBirthday = withoutBirthday
            .filter { c -> friends.none { sameName(it.name, c.name) } }
            .sortedBy { it.name.lowercase() },
    )
}

/**
 * Every Contact that has a real name (not just a phone number or email), with its birthday if saved.
 * One entry per Contact. Needs READ_CONTACTS.
 */
fun readContacts(context: Context): List<PhoneContact> {
    val found = LinkedHashMap<Long, PhoneContact>()
    context.contentResolver.query(
        ContactsContract.Contacts.CONTENT_URI,
        arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME_PRIMARY),
        "${ContactsContract.Contacts.DISPLAY_NAME_SOURCE} >= ?",
        arrayOf(ContactsContract.DisplayNameSources.NICKNAME.toString()),
        "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} ASC",
    )?.use { c ->
        while (c.moveToNext()) {
            val name = c.getString(1)?.trim()?.takeIf { it.isNotEmpty() } ?: continue
            found[c.getLong(0)] = PhoneContact(c.getLong(0), name, null, null)
        }
    }
    context.contentResolver.query(
        ContactsContract.Data.CONTENT_URI,
        arrayOf(Event.CONTACT_ID, Event.START_DATE),
        "${ContactsContract.Data.MIMETYPE} = ? AND ${Event.TYPE} = ?",
        arrayOf(Event.CONTENT_ITEM_TYPE, Event.TYPE_BIRTHDAY.toString()),
        null,
    )?.use { c ->
        while (c.moveToNext()) {
            val contact = found[c.getLong(0)] ?: continue
            if (contact.birthday != null) continue
            val (birthday, year) = c.getString(1)?.let(::parseContactDate) ?: continue
            found[contact.contactId] = contact.copy(birthday = birthday, birthYear = year)
        }
    }
    return found.values.toList()
}

/** The Contact's small photo, for showing in a list. */
fun readContactThumbnail(context: Context, contactId: Long): ByteArray? {
    val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId)
    return ContactsContract.Contacts.openContactPhotoInputStream(context.contentResolver, uri, false)
        ?.use { it.readBytes() }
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
