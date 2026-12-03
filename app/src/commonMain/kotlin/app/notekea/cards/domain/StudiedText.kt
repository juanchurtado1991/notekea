package app.notekea.cards.domain

import app.notekea.core.notes.domain.tasks.TaskFinder

/**
 * A note as its cards are made from it, by the code and not the model: without the lines nobody studies (a task, a
 * line that starts with a date, the properties Obsidian keeps for itself), a number before each line a card can
 * come from, which the model points at where it copied a sentence, and a table's cells after their columns' names.
 */
internal class StudiedText private constructor(
    /** The note as the model reads it: "[3] Renta: 870 € al mes". */
    val text: String,
    private val sentences: Map<Int, List<String>>
) {
    /** Of the line numbered [number], the sentence that writes the most of [answer]; null when no line has it. */
    fun sentenceOf(number: Int, answer: String): String? {
        val asked = CardWords.namingOf(text = answer)

        return sentences[number]?.maxByOrNull { sentence ->
            asked.count { CardWords.writes(text = sentence, word = it) }
        }
    }

    companion object {
        fun of(text: String): StudiedText {
            val sentences = mutableMapOf<Int, List<String>>()
            val written = text.lines()
            val own = OwnProperties.of(lines = written)

            val studied = written.filterIndexed { index, line ->
                index !in own && !isLeftOut(line = line)
            }

            val tables = TableLines.of(lines = studied)

            val lines = studied.mapIndexed { index, line ->
                val found = if (index in tables.heads) emptyList() else sentencesOf(line = line)
                if (found.isNotEmpty()) sentences[sentences.size + 1] = found
                if (found.isEmpty()) line else "[${sentences.size}] ${tables.rows[index] ?: line}"
            }

            return StudiedText(
                text = lines.joinToString(separator = "\n"),
                sentences = sentences
            )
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
        private val HEADING = Regex(pattern = "^\\s*#{1,6}\\s")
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
