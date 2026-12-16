package app.birthdaycalendar.sync

import app.birthdaycalendar.birthday.Birthday
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

/** One Facebook friend as read from Facebook's birthdays page during a Facebook Sync. */
data class CapturedFriend(
    val facebookId: String,
    val name: String,
    val profileLink: String?,
    val photoUrl: String?,
    val birthday: Birthday,
    val birthYear: Int?,
)

/**
 * Extracts every friend with a birthdate from raw data the birthdays page loaded
 * (embedded page JSON and network responses, forwarded verbatim by the in-app page script).
 * Shape-tolerant on purpose: any object with a name and a birthdate counts, wherever it sits.
 */
fun parseCapture(rawTexts: List<String>): List<CapturedFriend> {
    val found = LinkedHashMap<String, CapturedFriend>()
    for (document in rawTexts.flatMap(::jsonDocuments)) {
        walk(document) { friend -> found[friend.facebookId] = friend }
    }
    return found.values.toList()
}

/** A response may hold one JSON document, or several (one per line), optionally behind "for (;;);". */
private fun jsonDocuments(raw: String): List<JsonElement> {
    val text = raw.removePrefix("for (;;);")
    val whole = parseOrNull(text)
    if (whole != null) return listOf(whole)
    return text.lineSequence()
        .map { it.trim() }
        .filter { it.startsWith("{") || it.startsWith("[") }
        .mapNotNull(::parseOrNull)
        .toList()
}

private fun parseOrNull(text: String): JsonElement? =
    try {
        Json.parseToJsonElement(text)
    } catch (_: IllegalArgumentException) {
        null // SerializationException extends IllegalArgumentException
    }

private fun walk(root: JsonElement, onFriend: (CapturedFriend) -> Unit) {
    val stack = ArrayDeque<JsonElement>().apply { add(root) }
    while (stack.isNotEmpty()) {
        when (val node = stack.removeLast()) {
            is JsonArray -> stack.addAll(node)
            is JsonObject -> {
                toFriend(node)?.let(onFriend)
                stack.addAll(node.values)
            }
            else -> Unit
        }
    }
}

private fun toFriend(o: JsonObject): CapturedFriend? {
    val (birthday, birthYear) = parseBirthdate(o["birthdate"]) ?: return null
    if (!birthday.isValid()) return null
    return CapturedFriend(
        facebookId = o.string("id") ?: return null,
        name = o.string("name") ?: return null,
        profileLink = o.string("profile_url"),
        photoUrl = (o["profile_picture"] as? JsonObject)?.string("uri"),
        birthday = birthday,
        birthYear = birthYear,
    )
}

private val MONTH_DAY_YEAR = Regex("""(\d{1,2})/(\d{1,2})(?:/(\d{4}))?""")

/** Either {"day":D,"month":M,"year":Y?} or the string "MM/DD" / "MM/DD/YYYY". */
private fun parseBirthdate(element: JsonElement?): Pair<Birthday, Int?>? = when (element) {
    is JsonObject -> {
        val day = (element["day"] as? JsonPrimitive)?.intOrNull
        val month = (element["month"] as? JsonPrimitive)?.intOrNull
        if (day == null || month == null) null
        else Birthday(month, day) to (element["year"] as? JsonPrimitive)?.intOrNull
    }
    is JsonPrimitive -> element.contentOrNull?.let { MONTH_DAY_YEAR.matchEntire(it) }?.let { m ->
        Birthday(m.groupValues[1].toInt(), m.groupValues[2].toInt()) to m.groupValues[3].toIntOrNull()
    }
    else -> null
}

private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
