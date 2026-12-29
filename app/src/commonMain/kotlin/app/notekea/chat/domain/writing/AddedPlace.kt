package app.notekea.chat.domain.writing

import app.notekea.chat.domain.frame.NoteEntries
import app.notekea.core.domain.markdown.LineMarks

/** Where in a note a text is added, as the card says it before Do it: the headings of the note it goes under. */
internal object AddedPlace {
    /**
     * The headings of [before] that the lines [after] has beside its own are under, the outermost first: one place for
     * each part of the text that goes apart, empty above the first heading. One of several headings written alike says
     * which it is ("Plan (1/2)").
     */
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

    // Each line of [text] with the headings it is under, itself when it is one ([NoteEntries]).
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

    /** A heading by its [path], the headings it is under before its own; the [nth] of those written alike. */
    private data class Heading(val path: String, val nth: Int)

    private data class PlacedLine(
        val line: String,
        val over: List<Heading>
    )
}
