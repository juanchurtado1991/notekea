package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.tools.CutList
import app.notekea.chat.domain.tools.reading.TextOutline
import app.notekea.core.domain.StringPatterns
import app.notekea.core.notes.domain.TextFolder
import app.notekea.core.notes.domain.WordForms
import app.notekea.core.notes.domain.WordReader

/**
 * What a long note holds after the part a read shows: its headings and the paragraphs that write the task's words, so
 * an answer is not given from the first part alone.
 */
internal object LongNote {
    fun restOf(text: String, task: String, shown: Int, wordForms: WordForms): String {
        val named = TextOutline.of(text = text).filter { it.level > 0 }

        // The part the first characters end in, by its innermost heading, and every part that starts after them.
        val cut = named.lastOrNull {
            it.start < shown && it.end > shown
        }

        val parts = listOfNotNull(cut) + named.filter { it.start >= shown }

        val headings = CutList
            .inLine(parts.map { it.heading }, HEADINGS)
            .takeIf { it.isNotEmpty() }
            ?.let { "\nThe rest is under these headings: $it. Read one whole with section." }
            .orEmpty()

        val written = writingOf(
            text.drop(shown),
            task,
            wordForms.readerOf(listOf(text, task))
        )

        val found = written
            .takeIf { it.isNotEmpty() }
            ?.joinToString(
                separator = "\n",
                prefix = "\nFrom the rest, the paragraphs that write the task's words:\n"
            ) { "- $it" }
            .orEmpty()

        return "$headings$found\nWhat the note says is in all of it, not only in its first part."
    }

    // The paragraphs that write the task's rarest words, in the note's order: a word every paragraph writes
    // ("agreement" in a contract) tells none apart, so each word counts for less the more paragraphs write it. An
    // accent the person left out is no matter ("garantia"), one they wrote is: "cuánto" is not "en cuanto". A word that
    // looks like one of the task's to [reader] counts too: a paragraph too many is only read.
    private fun writingOf(rest: String, task: String, reader: WordReader): List<String> {
        val forms = HashMap<String, Set<String>>()
        val formsOf = { word: String -> forms.getOrPut(word) { reader.formsOf(word) } }
        val words = TextFolder.writtenWords(task).filter { it.length >= MIN_WORD }.distinct()

        val paragraphs = rest
            .split(StringPatterns.PARAGRAPH_BREAK)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val written = paragraphs.map { paragraph ->
            val lowered = paragraph.lowercase()
            val folded = TextFolder.fold(paragraph)
            val others = TextFolder.writtenWords(paragraph).distinct()

            words.filter { word ->
                word in lowered ||
                    word in folded ||
                    others.any { it != TextFolder.fold(word) && formsOf(it).any(formsOf(word)::contains) }
            }
        }

        val writers = written
            .flatten()
            .groupingBy { it }
            .eachCount()

        val best = written
            .mapIndexed { index, words ->
                index to words.sumOf { 1.0 / writers.getValue(it) }
            }.filter { it.second > 0.0 }
            .sortedByDescending { it.second }
            .take(n = PARAGRAPHS)
            .map { it.first }
            .sorted()

        var left = CHARS

        return best.mapNotNull { index ->
            val paragraph = paragraphs[index].take(PARAGRAPH_CHARS)
            left -= paragraph.length
            paragraph.takeIf { left >= 0 }
        }
    }

    private const val HEADINGS = 40
    private const val PARAGRAPHS = 5
    private const val PARAGRAPH_CHARS = 700
    private const val CHARS = 2_000
    private const val MIN_WORD = 4
}
