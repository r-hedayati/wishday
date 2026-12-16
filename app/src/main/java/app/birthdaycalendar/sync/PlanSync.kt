package app.birthdaycalendar.sync

import app.birthdaycalendar.friend.Friend
import app.birthdaycalendar.friend.FriendField
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/** What a Facebook Sync found. Nothing changes until the owner applies it. See GLOSSARY.md. */
data class SyncPreview(
    val newFriends: List<CapturedFriend>,
    /** Existing Friends whose name, Birthday or Birth Year Facebook changed. */
    val changes: List<FriendChange>,
    /** Friends from Facebook not seen this time. Always empty for an Incomplete Sync. */
    val leftFacebook: List<Friend>,
    /** Friends marked Left Facebook who were seen again. */
    val backOnFacebook: List<Friend>,
    /** Why this is an Incomplete Sync, or null when it is complete. */
    val incompleteReason: String?,
    /** The full list of Friends as it will be once the owner applies this preview. */
    val friendsAfterApply: List<Friend>,
) {
    val isIncomplete: Boolean get() = incompleteReason != null
}

data class FriendChange(val before: Friend, val after: Friend)

fun planSync(current: List<Friend>, captured: List<CapturedFriend>): SyncPreview {
    val capturedById = captured.associateBy { it.facebookId }
    val knownIds = current.mapNotNull { it.facebookId }.toSet()

    val incompleteReason = incompleteReason(current, captured)

    val changes = mutableListOf<FriendChange>()
    val left = mutableListOf<Friend>()
    val back = mutableListOf<Friend>()
    val updated = current.map { friend ->
        val facebookId = friend.facebookId ?: return@map friend
        val seen = capturedById[facebookId]
        when {
            seen != null -> {
                if (friend.leftFacebook) back += friend
                val after = merge(friend, seen).copy(leftFacebook = false)
                if (visiblyDifferent(friend, after)) changes += FriendChange(friend, after)
                after
            }
            incompleteReason == null && !friend.leftFacebook -> {
                left += friend
                friend.copy(leftFacebook = true)
            }
            else -> friend
        }
    }
    val newFriends = captured.filter { it.facebookId !in knownIds }

    return SyncPreview(
        newFriends = newFriends,
        changes = changes,
        leftFacebook = left,
        backOnFacebook = back,
        incompleteReason = incompleteReason,
        friendsAfterApply = updated + newFriends.map(::toNewFriend),
    )
}

/** Below this share of the Friends currently on Facebook, a sync is treated as incomplete. */
private const val MIN_SHARE_SEEN = 0.9

/**
 * A capture that lost a whole month, or noticeably many people, is far more likely a page
 * glitch than real departures, so it must not mark anyone as Left Facebook.
 */
private fun incompleteReason(current: List<Friend>, captured: List<CapturedFriend>): String? {
    val onFacebook = current.filter { it.facebookId != null && !it.leftFacebook }
    if (onFacebook.isEmpty()) return null

    val emptiedMonths = onFacebook.map { it.birthday.month }.toSet() - captured.map { it.birthday.month }.toSet()
    if (emptiedMonths.isNotEmpty()) {
        val names = emptiedMonths.sorted().joinToString { Month.of(it).getDisplayName(TextStyle.FULL, Locale.ENGLISH) }
        return "No friends found in $names"
    }
    if (captured.size < onFacebook.size * MIN_SHARE_SEEN) {
        return "Found ${captured.size} friends, but ${onFacebook.size} of your Friends are from Facebook"
    }
    return null
}

/** Facebook's data wins, except for fields the owner edited by hand. */
private fun merge(friend: Friend, seen: CapturedFriend): Friend {
    fun owns(field: FriendField) = field in friend.ownerEdits
    return friend.copy(
        name = if (owns(FriendField.NAME)) friend.name else seen.name,
        birthday = if (owns(FriendField.BIRTHDAY)) friend.birthday else seen.birthday,
        birthYear = if (owns(FriendField.BIRTH_YEAR)) friend.birthYear else seen.birthYear ?: friend.birthYear,
        profileLink = seen.profileLink ?: friend.profileLink,
        facebookPhotoUrl = seen.photoUrl ?: friend.facebookPhotoUrl,
    )
}

private fun visiblyDifferent(a: Friend, b: Friend) =
    a.name != b.name || a.birthday != b.birthday || a.birthYear != b.birthYear

private fun toNewFriend(c: CapturedFriend) = Friend(
    id = 0,
    name = c.name,
    birthday = c.birthday,
    birthYear = c.birthYear,
    facebookId = c.facebookId,
    profileLink = c.profileLink,
    facebookPhotoUrl = c.photoUrl,
)
