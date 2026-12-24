package app.notekea.suggestions.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.lineNumberAt
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.mentions.MentionFinder
import app.notekea.core.notes.domain.nameKeyOf
import app.notekea.core.platform.composed

/**
 * Notes that write another's name without linking it, one suggestion a note with the notes it names. Only a name
 * that can only be that note is taken: of two words or more ("Tía Rosa"), or one word with its capital in a sentence
 * ("Hogao", never "plan", nor "Home." starting one); a day's name, the note's own and those it links are left out.
 */
class MentionsFinder(
    private val linkFinder: LinkFinder,
    private val mentionFinder: MentionFinder
) {
    fun of(look: VaultLook): List<Suggestion.Mentions> {
        val names = namesOf(look)

        // How many words the names that start with each word have.
        val lengths = names.keys.groupBy({ it.substringBefore(' ') }, { it.split(' ').size }).mapValues { (_, counts) ->
            counts.toSet()
        }

        return look.written.mapNotNull { note ->
            val path = note.file.path
            val body = look.texts[path]?.body ?: return@mapNotNull null

            val linked = linkFinder.find(markdown = body).mapNotNull {
                look.resolver.closest(it, path)
            }

            val candidates = candidatesOf(
                text = nameKeyOf(body),
                names = names,
                lengths = lengths
            ).filterKeys {
                it != path && it !in linked
            }

            val named = firstMentions(
                body = body,
                candidates = candidates
            ).sortedBy { it.second.first }

            if (named.isEmpty()) return@mapNotNull null
            val first = named.first().second
            val line = body.lineNumberAt(first.first)

            Suggestion.Mentions(
                path,
                named.toMap(),
                line,
                first
            )
        }
    }

    // Each note's names a mention can only mean it by, as [keyOf] has them, with how they are written.
    private fun namesOf(look: VaultLook): Map<String, Pair<RelativePath, String>> = look
        .written
        .filter {
            look.dayOf(it.file.path) == null
        }.flatMap { note ->
            namesOf(note = note).map {
                keyOf(name = it) to (note.file.path to it)
            }
        }.groupBy(
            keySelector = { it.first },
            valueTransform = { it.second }
        )
        // A name two notes have could be either: it is left out. A note's alias that repeats its name is not two.
        .filterValues { named ->
            named.map { it.first }.distinct().size == 1
        }.mapValues { it.value.first() }

    private fun namesOf(note: NoteEntry): List<String> =
        (listOf(note.file.path.nameWithoutExtension) + note.metadata.aliases)
            .map { it.trim().composed() }
            .filter { isDistinct(it) }

    private fun isDistinct(name: String): Boolean {
        val words = name.split(StringPatterns.WHITESPACE).filter { it.isNotEmpty() }

        val isOneCapitalized =
            words.size == 1 &&
                name.length >= LEAST_LETTERS &&
                name.first().isUpperCase()

        return words.size >= 2 || isOneCapitalized
    }

    // The notes whose names [text] holds, word for word: a quick look before the Markdown is read.
    private fun candidatesOf(
        text: String,
        names: Map<String, Pair<RelativePath, String>>,
        lengths: Map<String, Set<Int>>
    ): Map<RelativePath, String> {
        val words = WORD
            .findAll(input = text)
            .map { it.value.removeSuffix("'s").removeSuffix("’s") }
            .toList()

        val found = mutableMapOf<RelativePath, String>()

        for (start in words.indices) {
            for (length in lengths[words[start]].orEmpty().filter { it <= 5 }) {
                if (start + length > words.size) continue

                val phrase = words
                    .subList(
                        fromIndex = start,
                        toIndex = start + length
                    ).joinToString(" ")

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
            ).mapNotNull { range ->
                val words = body.substring(range)
                val (path, written) = byKey[keyOf(words)] ?: return@mapNotNull null
                val isCapital = words.composed() == written && !isSentenceStart(body, range.first)

                (path to range).takeIf {
                    written.contains(' ') || isCapital
                }
            }.distinctBy { it.first }
    }

    // A name's key as its words: "Dr. Who" and "dr who" are one.
    private fun keyOf(name: String): String = WORD.findAll(input = nameKeyOf(name)).joinToString(" ") { it.value }

    // A word that starts a sentence, a line or a list item has its capital from there, not from its name.
    private fun isSentenceStart(body: String, index: Int): Boolean {
        val before = body.substring(startIndex = 0, endIndex = index).trimEnd {
            it == ' ' || it == '\t'
        }

        val line = before.substringAfterLast('\n').trimStart()

        return before.isEmpty() ||
            before.last() in SENTENCE_ENDS ||
            LineMarks.isOnlyMarks(line)
    }

    private companion object {
        const val LEAST_LETTERS = 4
        const val SENTENCE_ENDS = ".!?:\n"

        // An apostrophe parts two words, whatever it joins: "Rosa's", "l'Hogao", "Ankara'da". A hyphen makes one name
        // of two: "Ana-María" is not María.
        val WORD = Regex("[\\p{L}\\p{N}'’-]+")
    }
}
