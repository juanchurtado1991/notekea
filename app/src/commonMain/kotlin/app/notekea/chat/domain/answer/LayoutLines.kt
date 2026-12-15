package app.notekea.chat.domain.answer

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.TextFolder

/**
 * An overview's lines the vault itself shows wrong, left out by the code: a note sent to the folder it is already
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

    // The line names one note, and after it, in a few words, the folder the note is in: its whole path or its
    // last folder ("Reading list to the Books folder"). A note told after a colon ("Reading list: a list of books")
    // is kept, and a name inside a longer one ("2026-10-21" of "2026-10-21 Kickoff") is not one more note named.
    private fun isInPlace(line: String): Boolean {
        val plain = plainOf(text = line)
        val unplaced = plainOf(text = withoutFolders(line = line))

        val found = placed.filter { (name, _) ->
            " $name " in " $unplaced "
        }

        val named = found.filterNot { (name, _) ->
            found.any { (other, _) ->
                other != name && " $name " in " $other "
            }
        }

        // Two notes named, one sent where it is, the other elsewhere: the line is kept.
        val (name, folder) = named.singleOrNull() ?: return false
        if (isTold(line = line, name = name)) return false
        val after = " ${plain.substringAfter(delimiter = name).trim()} "

        return listOf(folder, folder.substringAfterLast(delimiter = '/')).any { place ->
            val words = " ${plainOf(text = place)} "
            val rest = after.replace(oldValue = words, newValue = " ").trim()
            words in after && rest.split(' ').count { it.isNotEmpty() } <= MOST_OTHER_WORDS
        }
    }

    // [line] past the folders it writes whole: "Meetings" names no template Meeting, nor "Journal/Daily" the template
    // Daily, while "Meeting to Templates" names that note, sent where it is (fresh 22, batches 20s and 21d).
    private fun withoutFolders(line: String): String {
        var left = line
        folders.forEach { left = left.replace(regex = it, replacement = " ") }
        return left
    }

    // Whether the note's name is followed by a colon in [line]: what comes after tells the note.
    private fun isTold(line: String, name: String): Boolean {
        val folded = TextFolder.fold(text = line).lowercase()

        val words = name
            .split(' ')
            .joinToString(separator = "\\p{L}*[^\\p{L}\\p{N}]+") { Regex.escape(it) }

        return Regex(pattern = "$words\\p{L}*[*_ ]*:").containsMatchIn(input = folded)
    }

    // Each word by its stem, its first letters: "Property notes" names the note Properties (fresh 22, batch 20r).
    private fun plainOf(text: String): String = TextFolder
        .fold(text = text)
        .lowercase()
        .split(NOT_WORD)
        .filter { it.isNotEmpty() }
        .joinToString(separator = " ") { it.take(n = STEM) }

    private companion object {
        val NOT_WORD = Regex(pattern = "[^\\p{L}\\p{N}]+")

        // "to the … folder": past these, the words after a note's name tell the note, not where it goes.
        const val MOST_OTHER_WORDS = 4

        const val STEM = 6
    }
}
