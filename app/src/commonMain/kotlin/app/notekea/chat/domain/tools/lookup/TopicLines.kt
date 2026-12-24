package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.frame.FrameWords
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.notes.domain.index.PassageSnippet

/** The few lines of a note that write a task's words, themselves or in the heading they stand under. */
internal object TopicLines {
    fun of(body: String, words: Set<String>): List<String> {
        val lines = linesOf(body)

        val written = lines.map { line ->
            val said = FrameWords.of(line)

            words.filter { word ->
                said.any { FrameWords.isAlike(word, it) }
            }
        }

        return RarestWords
            .bestOf(written, MOST)
            .map { lines[it].take(LINE_CHARS) }
    }

    // Each line without its marks, after its heading: "- Penicillin" under "## Allergies" is "Allergies: Penicillin".
    private fun linesOf(body: String): List<String> {
        var heading = ""

        return CalloutText
            .plain(body)
            .lines()
            .flatMap { line ->
                val marks = LineMarks.of(line)
                if (marks.isHeading) heading = marks.headingTitle
                val under = heading.takeIf { it.isNotEmpty() }?.let { "$it: " }.orEmpty()

                partsOf(line.substring(marks.boxStart).trim())
                    .filter { part ->
                        !marks.isHeading && part.any { it.isLetterOrDigit() }
                    }.map { under + it }
            }
    }

    // A paragraph on one line goes by its sentences: cut at its start, it would lose the one that writes the words.
    private fun partsOf(line: String): List<String> {
        if (line.length <= LINE_CHARS) return listOf(line)

        return PassageSnippet.SENTENCE
            .findAll(input = line)
            .map { it.value.trim() }
            .toList()
    }

    private const val MOST = 3
    private const val LINE_CHARS = 200
}
