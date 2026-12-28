package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.frame.FrameWords
import app.notekea.core.domain.WholeWord
import app.notekea.core.notes.domain.RelativePath

/**
 * Which of some notes write the words a search [asked] for, and which write one alike in place of one of them
 * ([FrameWords.isAlike]). No code knows in every language that "recipes" is "recipe" and "Luisa" is not "Luis", so the
 * two are told apart. The words asked and the texts of the notes are folded.
 */
internal class WordsWritten(private val asked: Set<String>, bodies: Map<RelativePath, String>) {
    private val searches = asked.associateWith { word ->
        Regex(WholeWord.START + Regex.escape(FrameWords.stemOf(word)) + REST_OF_WORD)
    }

    // By note that writes each word as it is or by one alike: all it writes of each.
    private val found: Map<RelativePath, Map<String, Set<String>>> = bodies
        .mapValues { (_, body) -> asked.associateWith { wordsIn(body, it) } }
        .filterValues { ofEach -> ofEach.values.all { it.isNotEmpty() } }

    /** The notes that write every word as asked. */
    val notes: Set<RelativePath> = found.filterValues { ofEach -> ofEach.all { (word, its) -> word in its } }.keys

    /** Each word other notes write in place of one asked, with those notes: the word of the most notes first. */
    val alike: List<Pair<String, List<RelativePath>>> = (found - notes)
        .flatMap { (note, ofEach) ->
            val inPlace = ofEach.filter { (word, its) -> word !in its }.values
            inPlace.flatten().distinct().map { it to note }
        }.groupBy({ it.first }, { it.second })
        .toList()
        .sortedWith(compareByDescending<Pair<String, List<RelativePath>>> { it.second.size }.thenBy { it.first })

    // The text is searched as it is, not split into its words: most notes write none of them.
    private fun wordsIn(body: String, word: String): Set<String> {
        if (FrameWords.stemOf(word) !in body) return emptySet()

        return searches
            .getValue(word)
            .findAll(body)
            .map { it.value }
            .filter { FrameWords.isAlike(it, word) }
            .toSet()
    }

    private companion object {
        const val REST_OF_WORD = "[\\p{L}\\p{N}]*"
    }
}
