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
            linesOf(body).map { note to it }
        }

        val written = lines.map { (_, line) ->
            val said = FrameWords.of(line)

            words.filter { word ->
                said.any { FrameWords.isAlike(word, it) }
            }
        }

        val ranked = RarestWords.rankedOf(written).groupBy { lines[it].first }

        return bodies
            .keys
            .filter { it in ranked }
            .associateWith { note ->
                givenOf(note, ranked.getValue(note)) { lines[it].second }
            }
    }

    // The paragraph of [note]: of its lines, the best first in [ranked], those that fit.
    private fun givenOf(note: RelativePath, ranked: List<Int>, lineAt: (Int) -> String): String {
        val label = "- Of ${note.bare()}, not read:"
        var left = (StepChunks.MOST_CHARS - label.length).coerceAtLeast(0)
        val longest = (left - QUOTE.length - 1).coerceAtLeast(0)

        // Quoted, as a table's row or a task of another note is none of the note read.
        val fitting = ranked
            .associateWith { "$QUOTE${lineAt(it).take(longest)}\"" }
            .filterValues { line ->
                val isFitting = line.length <= left
                if (isFitting) left -= line.length
                isFitting
            }

        return label + fitting
            .toList()
            .sortedBy { (at, _) -> at }
            .joinToString("") { (_, line) -> line }
    }

    // Each line without its marks, after its heading: "- Penicillin" under "## Allergies" is "Allergies: Penicillin".
    private fun linesOf(body: String): List<String> {
        val fences = FenceTracker()
        var heading = ""

        return CalloutText
            .plain(body)
            .lines()
            .flatMap { line ->
                val marks = LineMarks.of(line)
                val isHeading = !fences.read(line) && marks.isHeading
                if (isHeading) heading = marks.headingTitle
                val under = heading.takeIf { it.isNotEmpty() }?.let { "$it: " }.orEmpty()

                partsOf(line.substring(marks.boxStart).trim())
                    .filter { part ->
                        !isHeading && part.any { it.isLetterOrDigit() }
                    }.map { under + it }
            }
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
