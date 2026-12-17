package app.birthdaycalendar.friend

import java.text.Normalizer

/**
 * Whether [name] matches what the owner typed: every typed word must appear somewhere in the name,
 * in any order, ignoring case and accents. Persian and Arabic forms of ye and kaf count as the same
 * letter, since Facebook names use either.
 */
fun matchesSearch(name: String, query: String): Boolean {
    val words = fold(query).split(' ').filter { it.isNotEmpty() }
    val folded = fold(name)
    return words.all { it in folded }
}

private val ACCENTS = Regex("\\p{Mn}+")

private fun fold(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD).replace(ACCENTS, "")
        .replace('\u064A', '\u06CC') // Arabic ye -> Persian ye
        .replace('\u0649', '\u06CC') // alef maksura -> Persian ye
        .replace('\u0643', '\u06A9') // Arabic kaf -> Persian kaf
        .lowercase()
        .trim()
