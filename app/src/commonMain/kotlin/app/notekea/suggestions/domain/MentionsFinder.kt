package app.notekea.suggestions.domain

import app.notekea.core.domain.lineNumberAt
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.mentions.MentionFinder
import app.notekea.core.notes.domain.templates.DailyNotes

/**
 * Notes that write another's name without linking it, one suggestion a note with the notes it names. Only a name
 * that can only be that note is taken: of two words or more ("Tía Rosa"), or one word with its capital in a sentence
 * ("Hogao", never "plan", nor "Home." starting one); a day's name, the note's own and those it links are left out.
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

            val candidates = candidatesOf(
                text = body.lowercase(),
                names = names
            )
                .filterKeys {
                    it != path && it !in linked
                }

            val named = firstMentions(
                body = body,
                candidates = candidates
            ).sortedBy { it.second.first }

            if (named.isEmpty()) return@mapNotNull null
            val first = named.first().second
            val line = body.lineNumberAt(index = first.first)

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
                keyOf(name = it) to (note.file.path to it)
            }
        }
        .groupBy(
            keySelector = { it.first },
            valueTransform = { it.second }
        )
        // A name two notes have could be either: it is left out. A note's alias that repeats its name is not two.
        .filterValues { named ->
            named.map { it.first }.distinct().size == 1
        }
        .mapValues { it.value.first() }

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
        // "Rosa's" names Rosa too.
        val words = WORD
            .findAll(input = text)
            .map {
                it
                    .value
                    .removeSuffix(suffix = "'s")
                    .removeSuffix(suffix = "’s")
            }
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

    // Where each candidate first shows as plain words, all looked for at once so the longer of two names at a place
    // wins ("Abuela Rosa" over "Rosa"); one word counts only with its capital, inside a sentence.
    private fun firstMentions(
        body: String,
        candidates: Map<RelativePath, String>
    ): List<Pair<RelativePath, IntRange>> {
        if (candidates.isEmpty()) return emptyList()

        val byKey = candidates.entries.associate { (path, written) ->
            keyOf(name = written) to (path to written)
        }

        return mentionFinder
            .find(
                markdown = body,
                names = candidates.values.toList()
            )
            .mapNotNull { range ->
                val words = body.substring(range = range)
                val (path, written) = byKey[keyOf(name = words)] ?: return@mapNotNull null
                val isCapital = words == written && !isSentenceStart(body, range.first)

                (path to range).takeIf {
                    written.contains(char = ' ') || isCapital
                }
            }
            .distinctBy { it.first }
    }

    // A name as its words, lower-cased: "Dr. Who" and "dr who" are one.
    private fun keyOf(name: String): String =
        WORD.findAll(input = name.lowercase()).joinToString(separator = " ") { it.value }

    // A word that starts a sentence, a line or a list item has its capital from there, not from its name.
    private fun isSentenceStart(body: String, index: Int): Boolean {
        val before = body.substring(startIndex = 0, endIndex = index).trimEnd {
            it == ' ' || it == '\t'
        }

        val line = before.substringAfterLast(delimiter = '\n').trimStart()

        val isOnlyMarks = line.all {
            it in LINE_MARKS
        }

        return before.isEmpty() ||
            before.last() in SENTENCE_ENDS ||
            isOnlyMarks
    }

    private companion object {
        const val LEAST_LETTERS = 4
        const val MOST_WORDS = 5
        const val SENTENCE_ENDS = ".!?:\n"
        const val LINE_MARKS = "-*+#>0123456789.) []"
        val WHITESPACE = Regex(pattern = "\\s+")
        val WORD = Regex(pattern = "[\\p{L}\\p{N}'’-]+")
    }
}
