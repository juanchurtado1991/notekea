package app.notekea.suggestions.domain

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * Notes almost the same: one named as the other with more after it ("Arepas", "Arepas (Copy 1)"), and nine in ten
 * of their lines alike. A note too short to tell is left out.
 */
internal class DuplicatesFinder {
    fun of(look: VaultLook): List<Suggestion.Duplicate> {
        val named = look
            .written
            .filter {
                (look.texts[it.file.path]?.folded?.length ?: 0) >= LEAST_CHARACTERS
            }
            .sortedBy { nameOf(note = it) }

        return named.flatMapIndexed { index, note ->
            val name = nameOf(note = note)

            named
                .drop(n = index + 1)
                .takeWhile { nameOf(note = it).startsWith(prefix = name) }
                .filter { isAlike(first = note.file.path, second = it.file.path, look = look) }
                .map { Suggestion.Duplicate(path = note.file.path, copy = it.file.path) }
        }
    }

    private fun nameOf(note: NoteEntry): String = note.file.path.nameWithoutExtension.lowercase()

    // Nine in ten of the lines either has are in both.
    private fun isAlike(first: RelativePath, second: RelativePath, look: VaultLook): Boolean {
        val one = linesOf(path = first, look = look)
        val other = linesOf(path = second, look = look)
        val shared = one.intersect(other = other).size
        val all = one.union(other = other).size
        return all > 0 && shared * TENTHS >= all * ALIKE_TENTHS
    }

    private fun linesOf(path: RelativePath, look: VaultLook): Set<String> = look
        .texts[path]
        ?.folded
        .orEmpty()
        .lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()

    private companion object {
        const val LEAST_CHARACTERS = 40
        const val TENTHS = 10
        const val ALIKE_TENTHS = 9
    }
}
