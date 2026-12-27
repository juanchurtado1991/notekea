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
 * it is, never longer than a part of a result the context keeps, so it is never cut from its name ([StepChunks]). Each
 * line is written as its note has it, as a model that changes it copies it, and its heading apart, once.
 */
internal object TopicLines {
    /** What is given of each of [texts] that writes any of [words]. */
    fun of(texts: Map<RelativePath, String>, words: Set<String>): Map<RelativePath, String> {
        val lines = texts.flatMap { (note, text) -> linesOf(note, text) }
        val written = lines.map { line -> wordsIn("${line.section.heading}\n${line.text}", words) }

        // The places in [lines] of those that write any, by note, each note's best first.
        val ranked = RarestWords.rankedOf(written).groupBy { lines[it].section.note }

        return texts
            .keys
            .filter { it in ranked }
            .associateWith { note -> givenOf(note, ranked.getValue(note), lines) }
    }

    // A heading of a note with what is under it, up to the next; before the first heading, an empty one.
    private class Section(val note: RelativePath, val heading: String) {
        val shown: String = if (heading.isEmpty()) "" else "\n  Under \"$heading\":"
    }

    private class NoteLine(val section: Section, val text: String)

    // Those of [words] that [text] writes.
    private fun wordsIn(text: String, words: Set<String>): List<String> {
        val said = FrameWords.of(text)
        return words.filter { word -> said.any { FrameWords.isAlike(word, it) } }
    }

    // The paragraph of [note]: of its lines, the best first in [ranked], those that fit with their headings, in the
    // note's order.
    private fun givenOf(note: RelativePath, ranked: List<Int>, lines: List<NoteLine>): String {
        val label = "- Of ${note.bare()}, not read:"
        var left = StepChunks.MOST_CHARS - label.length
        val fitting = mutableListOf<Pair<Int, String>>()
        val sections = mutableSetOf<Section>()

        ranked.forEach { place ->
            val line = lines[place]
            val longest = StepChunks.MOST_CHARS - label.length - line.section.shown.length - QUOTE.length - 1

            // Quoted, as a table's row or a task of another note is none of the note read.
            val quoted = "$QUOTE${line.text.take(longest.coerceAtLeast(0))}\""
            val heading = if (line.section in sections) "" else line.section.shown
            val length = heading.length + quoted.length

            if (length <= left) {
                sections += line.section
                fitting += place to quoted
                left -= length
            }
        }

        return label + fitting
            .sortedBy { (place, _) -> place }
            .groupBy({ (place, _) -> lines[place].section }, { (_, quoted) -> quoted })
            .map { (section, quoted) -> section.shown + quoted.joinToString("") }
            .joinToString("")
    }

    // Each line of [text] that says something, as it is written, with the heading it stands under.
    private fun linesOf(note: RelativePath, text: String): List<NoteLine> {
        val fences = FenceTracker()
        val lines = mutableListOf<NoteLine>()
        var section = Section(note, "")

        text.lines().forEach { line ->
            val marks = LineMarks.of(line)
            val isHeading = !fences.read(line) && marks.isHeading

            if (isHeading) {
                section = Section(note, marks.headingTitle)
            } else {
                lines += partsOf(line)
                    .filter { part -> part.any { it.isLetterOrDigit() } }
                    .map { NoteLine(section, "${section.heading}: $it") }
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
