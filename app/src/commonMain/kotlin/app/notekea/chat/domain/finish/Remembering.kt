package app.notekea.chat.domain.finish

import app.notekea.core.notes.domain.RelativePath

/**
 * What a question back can be remembered as (`docs/agent-memory.md`, "How a line is written"): the task's words
 * that meant any of [notes] ([said], "Laura"), so the answer chosen becomes `"Laura" is [[Laura Castro]]`, built by
 * the app and never by the model.
 */
data class Remembering(
    val said: String,
    val notes: List<RelativePath>
) {
    /**
     * The memory's line for the [option] the person chose, when it names one of [notes]: by its path, else its name,
     * written as the option or within it; null when it names none, or several alike.
     */
    fun lineFor(option: String): String? {
        val chosen = option.trim().lowercase()

        val named = namedIn(chosen = chosen)

        // "Laura" within "Laura Castro" is no second note the option names.
        val note = named
            .filterNot { candidate ->
                named.any { isWithin(note = candidate, other = it) }
            }
            .singleOrNull() ?: return null

        val isShared = notes.count { it.nameWithoutExtension == note.nameWithoutExtension } > 1

        val link = if (isShared) {
            note.bare()
        } else {
            note.nameWithoutExtension
        }

        return "\"$said\" is [[$link]]"
    }

    // The notes [chosen] is the path or the name of, else those whose path, else whose name, it holds.
    private fun namedIn(chosen: String): List<RelativePath> {
        val exact = notes.filter { writtenOf(note = it).contains(element = chosen) }
        val byPath = notes.filter { chosen.contains(other = it.bare().lowercase()) }
        val byName = notes.filter { chosen.contains(other = it.nameWithoutExtension.lowercase()) }
        return exact.ifEmpty { byPath }.ifEmpty { byName }
    }

    private fun writtenOf(note: RelativePath): List<String> = listOf(
        note.bare().lowercase(),
        note.nameWithoutExtension.lowercase()
    )

    private fun isWithin(note: RelativePath, other: RelativePath): Boolean {
        val name = note.nameWithoutExtension.lowercase()
        val otherName = other.nameWithoutExtension.lowercase()
        return otherName.length > name.length && name in otherName
    }
}
