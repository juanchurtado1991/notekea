package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.markdown.LineMarks
import app.notekea.feature.chat.domain.frame.NoteEntries

internal object AddedPlace {
    fun of(before: String, after: String): List<String> {
        val held = placedIn(before)
        val headings = held.flatMap { it.over }.toSet()
        val left = held.toMutableList()

        return placedIn(after)
            .filterNot { left.remove(it) }
            .filter { it.line.isNotBlank() }
            .map { line -> line.over.lastOrNull { it in headings } }
            .distinct()
            .map { heading -> heading?.let { labelOf(it, headings) }.orEmpty() }
    }

    private fun labelOf(heading: Heading, all: Set<Heading>): String {
        val alike = all.count { it.path == heading.path }
        return if (alike > 1) "${heading.path} (${heading.nth}/$alike)" else heading.path
    }

    private fun placedIn(text: String): List<PlacedLine> {
        val lines = text.lines()
        val isCode = NoteEntries.fencedIn(lines)
        val met = mutableMapOf<String, Int>()

        return NoteEntries.placedIn(lines).mapIndexed { index, (line, section) ->
            val isHeading = !isCode[index] && LineMarks.of(line).isSectionHeading
            if (isHeading) met[section] = met.getOrElse(section) { 0 } + 1

            val paths = section.split(NoteEntries.UNDER).runningReduce { outer, own -> outer + NoteEntries.UNDER + own }
            PlacedLine(line, paths.mapNotNull { path -> met[path]?.let { Heading(path, it) } })
        }
    }

    private data class Heading(val path: String, val nth: Int)

    private data class PlacedLine(val line: String, val over: List<Heading>)
}
