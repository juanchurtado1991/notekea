package app.notekea.cards.domain

import app.notekea.core.notes.domain.tasks.TaskFinder

/**
 * A note as its cards are made from it, by the code and not the model: its paragraphs whole ([WholeLines]), without
 * the lines nobody studies (a task, a dated line, the properties Obsidian keeps for itself), a number before each
 * line a card can come from, for the model to point at, and a table's cells after their columns' names.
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

        private fun isLeftOut(line: String): Boolean {
            val isTask = TASKS.markerIn(line = line, lineStart = 0) != null
            return isTask || DATED.containsMatchIn(input = line)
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

        // A date where a line's text starts, after its quote, list or table mark and what emphasises or links it:
        // "- 2026-11-02 — ice: $370", "| 02/11/2026 | water | $57 |", "- **2026-11-02**: …", "- [[2026-11-02]] …".
        private val DATED = Regex(
            pattern = "^\\s*(?:>\\s*)*(?:(?:[-*+]|\\d+[.)]|\\|)\\s+)?[*_\\[]*" +
                "(?:\\d{4}-\\d{2}-\\d{2}|\\d{1,2}/\\d{1,2}/\\d{2,4})(?!\\d)"
        )
    }
}
