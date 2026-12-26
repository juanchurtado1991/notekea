package app.notekea.chat.domain.tools.lookup

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder
import app.notekea.core.notes.domain.WordReader

/** The words of the notes that look like those a search asks for, whether or not they are the same word. */
internal class NearWords(private val asked: List<String>, private val reader: WordReader) {
    private val folded = asked.map { TextFolder.fold(it) }
    private val forms = asked.map { reader.formsOf(it) }

    // By word: which of [asked] it is or looks like, by their place. A vault writes the same words over and over.
    private val alike = HashMap<String, Set<Int>>()

    /**
     * Each such word of [texts], with the notes that write it: those of the most notes first. A note counts when it
     * writes all that is asked, each word as it is or by one that looks like it.
     */
    fun of(texts: Map<RelativePath, String>): List<Pair<String, List<RelativePath>>> {
        val notes = mutableMapOf<String, MutableList<RelativePath>>()

        texts.forEach { (path, text) ->
            nearIn(text).forEach { notes.getOrPut(it) { mutableListOf() } += path }
        }

        return notes
            .map { (word, paths) -> word to paths.sortedBy { it.value } }
            .sortedWith(compareByDescending<Pair<String, List<RelativePath>>> { it.second.size }.thenBy { it.first })
    }

    private fun nearIn(text: String): List<String> {
        val found = TextFolder
            .writtenWords(text)
            .distinct()
            .filter { word -> alike.getOrPut(word) { alikeOf(word) }.isNotEmpty() }

        val near = found.filterNot { TextFolder.fold(it) in folded }
        if (near.isEmpty()) return emptyList()

        val isWhole = asked.indices.all { place ->
            found.any { place in alike.getValue(it) } || TextFolder.missingIn(text, asked[place]).isEmpty()
        }

        return if (isWhole) near else emptyList()
    }

    private fun alikeOf(word: String): Set<Int> {
        val plain = TextFolder.fold(word)
        val read = reader.formsOf(word)

        return asked.indices
            .filter { place -> plain == folded[place] || read.any { it in forms[place] } }
            .toSet()
    }
}
