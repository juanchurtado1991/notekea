package app.notekea.suggestions.domain

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.mentions.MentionFinder
import app.notekea.core.notes.domain.templates.DailyNotes

/**
 * Notes that write another's name without linking it, one suggestion a note with the notes it names. Only a name
 * that can only be that note is taken: of two words or more ("Tía Rosa"), or one word written with its capital
 * ("Hogao", never "plan" for a note Plan); a day's name, the note's own and the notes it already links are left out.
 */
class MentionsFinder(
    private val linkFinder: LinkFinder,
    private val mentionFinder: MentionFinder
) {
    private val dailyNotes = DailyNotes()

    fun of(look: VaultLook): List<Suggestion.Mentions> {
        val names = namesOf(look = look)

        val resolver = LinkResolver(
            notePaths = look.notes.map { it.file.path },
            attachmentPaths = look.attachments
        )

        return look.written.mapNotNull { note ->
            val path = note.file.path
            val body = look.texts[path]?.body ?: return@mapNotNull null

            val linked = linkFinder.find(markdown = body).mapNotNull {
                resolver.closest(link = it, source = path)
            }

            val named = candidatesOf(
                text = body.lowercase(),
                names = names
            )
                .filterKeys {
                    it != path && it !in linked
                }
                .mapNotNull { (target, written) ->
                    firstMention(body, written)?.let {
                        target to it
                    }
                }
                .sortedBy { it.second.first }

            if (named.isEmpty()) return@mapNotNull null
            val first = named.first().second
            val line = TextLines.lineOf(text = body, index = first.first)

            Suggestion.Mentions(
                path = path,
                named = named.toMap(),
                line = line,
                place = first
            )
        }
    }

    // Each note's names a mention can only mean it by, lower-cased, with how they are written.
    private fun namesOf(look: VaultLook): Map<String, Pair<RelativePath, String>> = look
        .written
        .filter {
            dailyNotes.dateOf(path = it.file.path, settings = look.daily) == null
        }
        .flatMap { note ->
            namesOf(note = note).map {
                it.lowercase() to (note.file.path to it)
            }
        }
        .groupBy(
            keySelector = { it.first },
            valueTransform = { it.second }
        )
        .filterValues { it.size == 1 }
        .mapValues { it.value.single() }

    private fun namesOf(note: NoteEntry): List<String> =
        (listOf(note.file.path.nameWithoutExtension) + note.metadata.aliases)
            .map { it.trim() }
            .filter { isDistinct(name = it) }

    private fun isDistinct(name: String): Boolean {
        val words = name.split(WHITESPACE).filter { it.isNotEmpty() }

        val isOneCapitalized =
            words.size == 1 &&
                name.length >= LEAST_LETTERS &&
                name.first().isUpperCase()

        return words.size >= 2 || isOneCapitalized
    }

    // The notes whose names [text] holds, word for word: a quick look before the Markdown is read.
    private fun candidatesOf(
        text: String,
        names: Map<String, Pair<RelativePath, String>>
    ): Map<RelativePath, String> {
        val words = WORD
            .findAll(input = text)
            .map { it.value }
            .toList()

        val found = mutableMapOf<RelativePath, String>()

        for (start in words.indices) {
            for (length in 1..MOST_WORDS) {
                if (start + length > words.size) break

                val phrase = words.subList(
                    fromIndex = start,
                    toIndex = start + length
                ).joinToString(separator = " ")

                names[phrase]?.let { (path, written) -> found[path] = written }
            }
        }

        return found
    }

    // Where [written] first shows as plain words, as it is written when it is one word.
    private fun firstMention(body: String, written: String): IntRange? = mentionFinder
        .find(markdown = body, names = listOf(written))
        .firstOrNull { range ->
            written.contains(char = ' ') || body.substring(range = range) == written
        }

    private companion object {
        const val LEAST_LETTERS = 4
        const val MOST_WORDS = 5
        val WHITESPACE = Regex(pattern = "\\s+")
        val WORD = Regex(pattern = "[\\p{L}\\p{N}'’-]+")
    }
}
