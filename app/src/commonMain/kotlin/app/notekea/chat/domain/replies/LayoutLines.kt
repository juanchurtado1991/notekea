package app.notekea.chat.domain.replies

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.TextFolder

/**
 * A layout's lines the vault itself shows wrong, left out by the code: a note sent to the folder it is already
 * in, and a line said again. Asked how its folders could be laid out, the 12B moved Reading list "to Books" and every
 * recipe to Recipes, some twice (held-out 14 and fresh 22, batch 20p).
 */
internal class LayoutLines(notes: Collection<NoteEntry>) {
    // Each note by its plain name and its folder; a note at the root is in no folder to be sent to.
    private val placed = notes.mapNotNull { note ->
        val folder = folderOf(note = note) ?: return@mapNotNull null
        plainOf(text = note.file.path.nameWithoutExtension) to folder
    }

    private val folders = placed
        .map { (_, folder) -> folder }
        .distinct()
        .sortedByDescending { it.length }
        .map { folder ->
            Regex(pattern = "(?<![\\p{L}\\p{N}])${Regex.escape(folder)}(?![\\p{L}\\p{N}])")
        }

    /** [text] without the lines that name one note, then the folder it is already in, nor a line twice. */
    fun kept(text: String): String {
        val seen = HashSet<String>()

        return text
            .lines()
            .filter { line ->
                val isNew = line.isBlank() || seen.add(element = line.trim())
                isNew && !isInPlace(line = line)
            }
            .joinToString(separator = "\n")
    }

    private fun folderOf(note: NoteEntry): String? = note
        .file
        .path
        .parent
        ?.takeUnless { it.isRoot }
        ?.value

    // The line names one note, and after it, in a few words, the folder the note is in, its whole path or its last
    // folder, as the place it ends in ("Reading list to the Books folder", "Reading list: Move to Books (with the
    // others)"): never one it leaves ("from Books to Personal") or another inside or around it ("Recipes/New"). A
    // name inside a longer one ("2026-10-21" of "2026-10-21 Kickoff") is not one more note named.
    private fun isInPlace(line: String): Boolean {
        // The reason told after the place is left out, with the notes it names, unless the parentheses are of the
        // note's own name.
        val brief = line.replace(regex = REASON, replacement = " ")

        val told = listOf(brief, line).firstOrNull {
            namedIn(line = it).isNotEmpty()
        } ?: return false

        // Two notes named, one sent where it is, the other elsewhere: the line is kept.
        val (name, folder) = namedIn(line = told).singleOrNull() ?: return false

        val after = plainOf(text = told)
            .substringAfter(delimiter = name)
            .trim()
            .split(' ')

        val whole = plainOf(text = folder).split(' ')
        val last = whole.takeLastWhile { it != INSIDE }

        return endsIn(words = after, place = whole) || endsIn(words = after, place = last)
    }

    // The notes [line] names, each with its folder.
    private fun namedIn(line: String): List<Pair<String, String>> {
        val unplaced = plainOf(text = withoutFolders(line = line))

        val found = placed.filter { (name, _) ->
            " $name " in " $unplaced "
        }

        return found.filterNot { (name, _) ->
            found.any { (other, _) ->
                other != name && " $name " in " $other "
            }
        }
    }

    // Whether [words] end in [place], a word after it at most ("folder") and a few before.
    private fun endsIn(words: List<String>, place: List<String>): Boolean {
        val start = (words.size - place.size downTo 0).firstOrNull {
            words.subList(
                fromIndex = it,
                toIndex = it + place.size
            ) == place
        } ?: return false

        val rest = words.drop(n = start + place.size)
        val isOther = words.getOrNull(index = start - 1) == INSIDE || INSIDE in rest

        return !isOther &&
            rest.size <= MOST_WORDS_AFTER &&
            start + rest.size <= MOST_OTHER_WORDS
    }

    // [line] past the folders it writes whole: "Meetings" names no template Meeting, nor "Journal/Daily" the template
    // Daily, while "Meeting to Templates" names that note, sent where it is (fresh 22, batches 20s and 21d).
    private fun withoutFolders(line: String): String {
        var left = line
        folders.forEach { left = left.replace(regex = it, replacement = " ") }
        return left
    }

    // Each word by its stem, its first letters: "Property notes" names the note Properties (fresh 22, batch 20r). The
    // "/" between two folders is a word of its own.
    private fun plainOf(text: String): String = TextFolder
        .fold(text = text)
        .lowercase()
        .replace(oldValue = INSIDE, newValue = " $INSIDE ")
        .split(NOT_WORD)
        .filter { it.isNotEmpty() }
        .joinToString(separator = " ") { it.take(n = STEM) }

    private companion object {
        val NOT_WORD = Regex(pattern = "[^\\p{L}\\p{N}/]+")
        const val INSIDE = "/"

        // Why a note would move, told after where it goes.
        val REASON = Regex(pattern = "\\([^)]*\\)?")

        // "to the … folder": past these, the words after a note's name tell the note, not where it goes.
        const val MOST_OTHER_WORDS = 4
        const val MOST_WORDS_AFTER = 1

        const val STEM = 6
    }
}
