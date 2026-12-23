package app.notekea.suggestions.domain

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf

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
            }.sortedBy { nameOf(it) }

        return named.flatMapIndexed { index, note ->
            val name = nameOf(note)

            named
                .drop(n = index + 1)
                .takeWhile { nameOf(note = it).startsWith(name) }
                .filter { isAlike(note.file.path, it.file.path, look) }
                .map { Suggestion.Duplicate(note.file.path, it.file.path) }
        }
    }

    private fun nameOf(note: NoteEntry): String = nameKeyOf(note.file.path.nameWithoutExtension)

    // Nine in ten of the lines either has are in both.
    private fun isAlike(first: RelativePath, second: RelativePath, look: VaultLook): Boolean {
        val one = linesOf(first, look)
        val other = linesOf(second, look)
        val shared = one.intersect(other).size
        val all = one.union(other).size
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
