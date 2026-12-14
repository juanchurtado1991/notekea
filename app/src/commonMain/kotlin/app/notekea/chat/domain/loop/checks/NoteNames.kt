package app.notekea.chat.domain.loop.checks

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder

/** Whether an answer names a note, read as a person reads it: punctuation, accents and case aside. */
internal object NoteNames {
    // Whether [answer] names the note at [path]: by its name without its date ("Design review" of "2026-10-23 Design
    // review"), punctuation and accents aside. A note named by its date alone (a daily note) is taken as named.
    fun isNamed(path: RelativePath, answer: String): Boolean {
        val name = nameOf(path = path)
        return name.isBlank() || name in plainOf(text = answer)
    }

    /** Whether the note at [path] has a name of words, not its date alone (a daily note). */
    fun isWorded(path: RelativePath): Boolean = nameOf(path = path).isNotBlank()

    private fun nameOf(path: RelativePath): String = plainOf(
        text = path
            .bare()
            .substringAfterLast(delimiter = '/')
            .replace(regex = DATED, replacement = " ")
    )

    private fun plainOf(text: String): String = TextFolder
        .fold(text = text)
        .lowercase()
        .replace(regex = NOT_WORD, replacement = " ")
        .split(' ')
        .filter { it.isNotEmpty() }
        .joinToString(separator = " ")

    private val DATED = Regex(pattern = "\\d{4}-\\d{2}-\\d{2}")
    private val NOT_WORD = Regex(pattern = "[^\\p{L}\\p{N}]+")
}
