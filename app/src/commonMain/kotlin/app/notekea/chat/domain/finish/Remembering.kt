package app.notekea.chat.domain.finish

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf

/**
 * What a question back can be remembered as: the task's words that meant any of [notes] ([said], "Laura"), so the
 * answer chosen becomes `"Laura" is [[Laura Castro]]`, built by the app and never by the model.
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
        val chosen = nameKeyOf(option.trim())

        val named = namedIn(chosen)

        // "Laura" within "Laura Castro" is no second note the option names.
        val note = named
            .filterNot { candidate ->
                named.any { isWithin(candidate, it) }
            }.singleOrNull() ?: return null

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
        val exact = notes.filter { writtenOf(note = it).contains(chosen) }
        val byPath = notes.filter { chosen.contains(nameKeyOf(it.bare())) }
        val byName = notes.filter { chosen.contains(nameKeyOf(it.nameWithoutExtension)) }
        return exact.ifEmpty { byPath }.ifEmpty { byName }
    }

    private fun writtenOf(note: RelativePath): List<String> = listOf(
        nameKeyOf(note.bare()),
        nameKeyOf(note.nameWithoutExtension)
    )

    private fun isWithin(note: RelativePath, other: RelativePath): Boolean {
        val name = nameKeyOf(note.nameWithoutExtension)
        val otherName = nameKeyOf(other.nameWithoutExtension)
        return otherName.length > name.length && name in otherName
    }
}
