package app.notekea.feature.chat.domain.replies

import app.notekea.core.common.WholeWord
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.TextFolder

internal class LayoutLines(notes: Collection<NoteEntry>) {
    private val placed = notes.mapNotNull { note ->
        val folder = folderOf(note) ?: return@mapNotNull null
        plainOf(text = note.file.path.nameWithoutExtension) to folder
    }

    private val folders = placed
        .map { (_, folder) -> folder }
        .distinct()
        .sortedByDescending { it.length }
        .map { WholeWord.of(it) }

    fun kept(text: String): String {
        val seen = HashSet<String>()

        return text
            .lines()
            .filter { line ->
                val isNew = line.isBlank() || seen.add(line.trim())
                isNew && !isInPlace(line)
            }.joinToString("\n")
    }

    private fun folderOf(note: NoteEntry): String? = note
        .file
        .path
        .parent
        ?.takeUnless { it.isRoot }
        ?.value

    private fun isInPlace(line: String): Boolean {
        val brief = line.replace(REASON, " ")

        val told = listOf(brief, line).firstOrNull {
            namedIn(it).isNotEmpty()
        } ?: return false

        val (name, folder) = namedIn(told).singleOrNull() ?: return false

        val after = plainOf(text = told)
            .substringAfter(delimiter = name)
            .trim()
            .split(' ')

        val whole = plainOf(text = folder).split(' ')
        val last = whole.takeLastWhile { it != INSIDE }

        return endsIn(after, whole) || endsIn(after, last)
    }

    private fun namedIn(line: String): List<Pair<String, String>> {
        val unplaced = plainOf(withoutFolders(line))

        val found = placed.filter { (name, _) ->
            " $name " in " $unplaced "
        }

        return found.filterNot { (name, _) ->
            found.any { (other, _) ->
                other != name && " $name " in " $other "
            }
        }
    }

    private fun endsIn(words: List<String>, place: List<String>): Boolean {
        val start = (words.size - place.size downTo 0).firstOrNull {
            words.subList(fromIndex = it, toIndex = it + place.size) == place
        } ?: return false

        val rest = words.drop(start + place.size)
        val isOther = words.getOrNull(index = start - 1) == INSIDE || INSIDE in rest

        return !isOther &&
            rest.size <= MOST_WORDS_AFTER &&
            start + rest.size <= MOST_OTHER_WORDS
    }

    private fun withoutFolders(line: String): String {
        var left = line
        folders.forEach { left = left.replace(it, " ") }
        return left
    }

    // Words are stemmed to their first letters ("Property" matches Properties), and "/" between folders is its own
    // word.
    private fun plainOf(text: String): String = TextFolder
        .fold(text = text)
        .replace(oldValue = INSIDE, newValue = " $INSIDE ")
        .split(NOT_WORD)
        .filter { it.isNotEmpty() }
        .joinToString(" ") { it.take(STEM) }

    private companion object {
        val NOT_WORD = Regex("[^\\p{L}\\p{N}/]+")
        const val INSIDE = "/"

        val REASON = Regex("\\([^)]*\\)?")

        const val MOST_OTHER_WORDS = 4
        const val MOST_WORDS_AFTER = 1

        const val STEM = 6
    }
}
