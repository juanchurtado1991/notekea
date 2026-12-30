package app.notekea.feature.chat.domain.tools.lookup

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.notes.domain.index.PassageSnippet
import app.notekea.feature.chat.domain.context.StepChunks
import app.notekea.feature.chat.domain.frame.FrameWords

internal object TopicLines {
    fun of(texts: Map<RelativePath, String>, words: Set<String>): Map<RelativePath, String> {
        val lines = texts.flatMap { (note, text) -> linesOf(note, text) }
        val written = lines.map { line -> wordsIn("${line.section.heading}\n${line.text}", words) }

        val ranked = RarestWords.rankedOf(written).groupBy { lines[it].section.note }

        return texts
            .keys
            .filter { it in ranked }
            .associateWith { note -> givenOf(note, ranked.getValue(note), lines) }
    }

    private class Section(val note: RelativePath, val heading: String) {
        val shown: String = if (heading.isEmpty()) "" else "\n  Under \"$heading\":"
    }

    private class NoteLine(val section: Section, val text: String)

    private fun wordsIn(text: String, words: Set<String>): List<String> {
        val said = FrameWords.of(text)
        return words.filter { word -> said.any { FrameWords.isAlike(word, it) } }
    }

    private fun givenOf(note: RelativePath, ranked: List<Int>, lines: List<NoteLine>): String {
        val label = "- Of ${note.bare()}, not read:"
        var left = StepChunks.MOST_CHARS - label.length
        val fitting = mutableListOf<Pair<Int, String>>()
        val sections = mutableSetOf<Section>()

        ranked.forEach { place ->
            val line = lines[place]
            val longest = StepChunks.MOST_CHARS - label.length - line.section.shown.length - QUOTE.length - 1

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
                    .map { NoteLine(section, it) }
            }
        }

        return lines
    }

    private fun partsOf(line: String): List<String> {
        if (line.length <= StepChunks.MOST_CHARS) return listOf(line)

        return PassageSnippet.SENTENCE
            .findAll(input = line)
            .map { it.value.trim() }
            .toList()
    }

    private const val QUOTE = "\n  \""
}
