package app.notekea.cards.domain

import app.notekea.core.notes.domain.tasks.TaskFinder

/**
 * A note as its cards are made from it, by the code and not the model: its paragraphs whole ([WholeLines]), without
 * the lines nobody studies (a task, a dated line, links alone, a template's blank, Obsidian's own properties), a
 * number before each line a card can come from, for the model to point at, and a table's cells after their columns.
 */
internal class StudiedText private constructor(
    /** The note as the model reads it: "[3] Renta: 870 € al mes". */
    val text: String,
    private val lines: Map<Int, StudiedLine>
) {
    /** The line numbered [number]; null when the note numbers no such line. */
    fun lineOf(number: Int): StudiedLine? = lines[number]

    companion object {
        fun of(text: String): StudiedText {
            val written = WholeLines.of(lines = text.lines())
            val own = OwnProperties.of(lines = written)

            val studied = written.filterIndexed { index, line ->
                index !in own && !isLeftOut(line = line)
            }

            val tables = TableLines.of(lines = studied)
            val lines = mutableMapOf<Int, StudiedLine>()
            var headings = emptyList<String>()

            val numbered = studied.mapIndexed { index, line ->
                headings = headingsAt(line = line, above = headings)
                val sentences = if (index in tables.heads) emptyList() else sentencesOf(line = line)
                val row = tables.rows[index] ?: line
                val shown = row.trim()
                val read = StudiedLine(shown = shown, headings = headings, sentences = sentences)
                if (sentences.isNotEmpty()) lines[lines.size + 1] = read
                if (sentences.isEmpty()) line else "[${lines.size}] $row"
            }

            return StudiedText(
                text = numbered.joinToString(separator = "\n"),
                lines = lines
            )
        }

        // The headings [line] is under: with itself at its level when it is a heading, else those [above] it.
        private fun headingsAt(line: String, above: List<String>): List<String> {
            val marks = HEADING
                .find(input = line)
                ?.groupValues
                ?.get(index = 1)
                ?: return above

            val title = line.trim().drop(n = marks.length).trim()

            return above.take(n = marks.length - 1) + title
        }

        // A line nobody studies: a task, a line that starts with a date, links and nothing else (an index's way to
        // other notes), a template's blank to fill in. The developer's review of 2026-12-03: "What is the renovation
        // budget?", "Renovation budget", of a link in Home; "¿Cuál es la renta mensual?", "[IMPORTE] euros".
        private fun isLeftOut(line: String): Boolean {
            val isTask = TASKS.markerIn(line = line, lineStart = 0) != null
            val isDated = DATED.containsMatchIn(input = line)
            val isIndex = LINKS_ALONE.matches(input = line)
            val isBlank = BLANK.containsMatchIn(input = line)

            return isTask ||
                isDated ||
                isIndex ||
                isBlank
        }

        // The sentences of [line] a card can come from, its mark left out: none of a heading, and none too short to
        // be found in the note again; a line of short pieces only ("Dr. Paz. Sala 2. 9:00.") is one.
        private fun sentencesOf(line: String): List<String> {
            if (HEADING.containsMatchIn(input = line)) return emptyList()

            val unmarked = MARK.replace(input = line, replacement = "")
            val written = unmarked.trim(TABLE_EDGE, ' ')

            return written
                .split(SENTENCE_END)
                .filter(CardFormat::isSentence)
                .ifEmpty { listOf(written).filter(CardFormat::isSentence) }
        }

        private const val TABLE_EDGE = '|'
        private val TASKS = TaskFinder()
        private val HEADING = Regex(pattern = "^\\s*(#{1,6})\\s")
        private val MARK =
            Regex(pattern = "^\\s*(?:>\\s*)*(?:(?:[-*+]|\\d+[.)])\\s+(?:\\[.]\\s+)?)?")
        private val SENTENCE_END = Regex(pattern = "(?<=[.!?])\\s+(?=[\\p{Lu}\\d¿¡])")

        // A line of links and what joins them, after its quote, list or table mark: "- [[Outline]]",
        // "[[Mortgage]] · [[Car Loan]]", "| [[Sprint 44]] | [[Sprint 45]] |".
        private val LINKS_ALONE = Regex(
            pattern = "^\\s*(?:>\\s*)*(?:(?:[-*+]|\\d+[.)]|\\|)\\s+)?" +
                "(?:(?:\\[\\[[^\\]]+]]|\\[[^\\]]+]\\([^)]+\\))(?:[\\s·,;|/–—-]|→)*)+\\s*$"
        )

        // A blank a template leaves to fill in, in capitals between brackets or between braces: "[IMPORTE]",
        // "[NOMBRE DEL INQUILINO]", "{{date}}"; a link and a task's box are no blank.
        private val BLANK = Regex(
            pattern = "(?<!\\[)\\[\\p{Lu}[\\p{Lu} _-]{2,}](?![\\](])|\\{\\{[^}]+}}"
        )

        // A date where a line's text starts, after its quote, list or table mark and what emphasises or links it:
        // "- 2026-11-02 — ice: $370", "| 02/11/2026 | water | $57 |", "- **2026-11-02**: …", "- [[2026-11-02]] …".
        private val DATED = Regex(
            pattern = "^\\s*(?:>\\s*)*(?:(?:[-*+]|\\d+[.)]|\\|)\\s+)?[*_\\[]*" +
                "(?:\\d{4}-\\d{2}-\\d{2}|\\d{1,2}/\\d{1,2}/\\d{2,4})(?!\\d)"
        )
    }
}
