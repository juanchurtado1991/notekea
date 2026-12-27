package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.context.StepChunks
import app.notekea.chat.domain.frame.FrameWords
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.PassageSnippet

/**
 * The lines of some notes that write a task's words, themselves or in the heading they stand under: of each note, those
 * with the words rarest in all of them, in the note's order. What is given of a note is one paragraph that says whose
 * it is, never longer than a part of a result the context keeps, so it is never cut from its name ([StepChunks]).
 */
internal object TopicLines {
    /** What is given of each of [bodies] that writes any of [words]. */
    fun of(bodies: Map<RelativePath, String>, words: Set<String>): Map<RelativePath, String> {
        val lines = bodies.flatMap { (note, body) ->
            linesOf(body).map { NoteLine(note, it) }
        }

        val written = lines.map { line -> wordsIn(line.text, words) }

        // The places in [lines] of those that write any, by note, each note's best first.
        val ranked = RarestWords.rankedOf(written).groupBy { lines[it].note }

        return bodies
            .keys
            .filter { it in ranked }
            .associateWith { note -> givenOf(note, ranked.getValue(note), lines) }
    }

    private class NoteLine(val note: RelativePath, val text: String)

    // Those of [words] that [line] writes.
    private fun wordsIn(line: String, words: Set<String>): List<String> {
        val said = FrameWords.of(line)
        return words.filter { word -> said.any { FrameWords.isAlike(word, it) } }
    }

    // The paragraph of [note]: of its lines, the best first in [ranked], those that fit, in the note's order.
    private fun givenOf(note: RelativePath, ranked: List<Int>, lines: List<NoteLine>): String {
        val label = "- Of ${note.bare()}, not read:"
        var left = (StepChunks.MOST_CHARS - label.length).coerceAtLeast(0)
        val longest = (left - QUOTE.length - 1).coerceAtLeast(0)
        val fitting = mutableListOf<Pair<Int, String>>()

        ranked.forEach { place ->
            // Quoted, as a table's row or a task of another note is none of the note read.
            val quoted = "$QUOTE${lines[place].text.take(longest)}\""

            if (quoted.length <= left) {
                fitting += place to quoted
                left -= quoted.length
            }
        }

        return label + fitting
            .sortedBy { (place, _) -> place }
            .joinToString("") { (_, quoted) -> quoted }
    }

    // Each line without its marks, after its heading: "- Penicillin" under "## Allergies" is "Allergies: Penicillin".
    private fun linesOf(body: String): List<String> {
        val fences = FenceTracker()
        val lines = mutableListOf<String>()
        var heading = ""

        CalloutText.plain(body).lines().forEach { line ->
            val marks = LineMarks.of(line)
            val isHeading = !fences.read(line) && marks.isHeading

            if (isHeading) {
                heading = marks.headingTitle
            } else {
                val under = if (heading.isEmpty()) "" else "$heading: "

                lines += partsOf(line.substring(marks.boxStart).trim())
                    .filter { part -> part.any { it.isLetterOrDigit() } }
                    .map { under + it }
            }
        }

        return lines
    }

    // A paragraph on one line goes by its sentences: cut at its start, it would lose the one that writes the words.
    private fun partsOf(line: String): List<String> {
        if (line.length <= StepChunks.MOST_CHARS) return listOf(line)

        return PassageSnippet.SENTENCE
            .findAll(input = line)
            .map { it.value.trim() }
            .toList()
    }

    private const val QUOTE = "\n  \""
}
