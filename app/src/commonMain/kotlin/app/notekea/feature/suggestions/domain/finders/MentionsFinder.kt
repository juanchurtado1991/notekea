package app.notekea.feature.suggestions.domain.finders

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.common.lineNumberAt
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.text.composed
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.mentions.MentionFinder
import app.notekea.feature.suggestions.domain.Suggestion
import app.notekea.feature.suggestions.domain.VaultLook

class MentionsFinder(private val linkFinder: LinkFinder, private val mentionFinder: MentionFinder) {
    fun of(look: VaultLook): List<Suggestion.Mentions> {
        val names = namesOf(look)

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

            val named = firstMentions(body = body, candidates = candidates).sortedBy { it.second.first }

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

    private fun namesOf(look: VaultLook): Map<String, Pair<RelativePath, String>> = look
        .written
        .filter {
            look.dayOf(it.file.path) == null
        }.flatMap { note ->
            namesOf(note = note).map {
                keyOf(name = it) to (note.file.path to it)
            }
        }.groupBy(keySelector = { it.first }, valueTransform = { it.second })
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

    private fun candidatesOf(
        text: String,
        names: Map<String, Pair<RelativePath, String>>,
        lengths: Map<String, Set<Int>>
    ): Map<RelativePath, String> {
        val words = WORD.findAll(input = text).map { it.value }.toList()

        val found = mutableMapOf<RelativePath, String>()

        for (start in words.indices) {
            for (length in lengths[words[start]].orEmpty()) {
                if (start + length > words.size) continue

                val phrase = words
                    .subList(fromIndex = start, toIndex = start + length)
                    .joinToString(" ")

                names[phrase]?.let { (path, written) -> found[path] = written }
            }
        }

        return found
    }

    private fun firstMentions(body: String, candidates: Map<RelativePath, String>): List<Pair<RelativePath, IntRange>> {
        if (candidates.isEmpty()) return emptyList()

        val byKey = candidates.entries.associate { (path, written) ->
            keyOf(name = written) to (path to written)
        }

        return mentionFinder
            .find(markdown = body, names = candidates.values.toList())
            .mapNotNull { range ->
                val words = body.substring(range)
                val (path, written) = byKey[keyOf(words)] ?: return@mapNotNull null
                val isCapital = words.composed() == written && !isSentenceStart(body, range.first)

                (path to range).takeIf {
                    written.contains(' ') || isCapital
                }
            }.distinctBy { it.first }
    }

    private fun keyOf(name: String): String = WORD.findAll(input = nameKeyOf(name)).joinToString(" ") { it.value }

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

        val WORD = Regex("[\\p{L}\\p{N}-]+")
    }
}
