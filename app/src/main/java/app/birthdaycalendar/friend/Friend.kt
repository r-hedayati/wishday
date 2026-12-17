package app.birthdaycalendar.friend

import app.birthdaycalendar.birthday.Birthday
import java.time.LocalTime

/** Any person whose Birthday the app tracks. See GLOSSARY.md. */
data class Friend(
    /** 0 until the Friend is saved. */
    val id: Long,
    val name: String,
    val birthday: Birthday,
    val birthYear: Int? = null,
    /** Reminders are off until the owner turns them on for this Friend. */
    val reminderOn: Boolean = false,
    /** Replaces the Default Reminder Time for this Friend when set. */
    val personalReminderTime: LocalTime? = null,
    /** Identifies the Friend across Facebook Syncs; null for Friends not from Facebook. */
    val facebookId: String? = null,
    /** For opening the profile only; changes when the person renames their account. */
    val profileLink: String? = null,
    val facebookPhotoUrl: String? = null,
    val leftFacebook: Boolean = false,
    /** Fields the owner changed by hand; a Facebook Sync never overwrites them. */
    val ownerEdits: Set<FriendField> = emptySet(),
    /** Close Friends also get a Week-ahead Reminder. Only the owner sets this; a sync never does. */
    val closeFriend: Boolean = false,
    /** The owner's own notes, shown in the Week-ahead Reminder. */
    val giftIdeas: String = "",
)

/** Fields of a Friend that the owner can edit and a Facebook Sync can also supply. */
enum class FriendField { NAME, BIRTHDAY, BIRTH_YEAR }

/** The owner's hand edit: changed fields become Owner Edits, so a Facebook Sync leaves them alone. */
fun Friend.edited(name: String, birthday: Birthday, birthYear: Int?): Friend = copy(
    name = name,
    birthday = birthday,
    birthYear = birthYear,
    ownerEdits = ownerEdits +
        setOfNotNull(
            FriendField.NAME.takeIf { name != this.name },
            FriendField.BIRTHDAY.takeIf { birthday != this.birthday },
            FriendField.BIRTH_YEAR.takeIf { birthYear != this.birthYear },
        ),
)
