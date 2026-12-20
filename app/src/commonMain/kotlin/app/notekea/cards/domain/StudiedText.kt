package app.notekea.cards.domain

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.notes.domain.tasks.TaskFinder

/**
 * A note as its cards are made from it, by the code and not the model: its paragraphs whole ([WholeLines]), without
 * the lines nobody studies (a task, a dated line, links alone, a template's blank, Obsidian's own properties), a
 * number before each line a card can come from, for the model to point at, and a table's cells after their columns.
 */
internal class StudiedText private constructor(
    /** The note as the model reads it: "[3] Renta: 870 € al mes". */
    val text: String,
    private val lines: Map<Int, StudiedLine>,
    /** The numbers of the note's own properties' lines ("[2] Garden plan, season: spring"), each a fact of it. */
    val properties: List<Int> = emptyList()
) {
    /** The line numbered [number]; null when the note numbers no such line. */
    fun lineOf(number: Int): StudiedLine? = lines[number]

    companion object {
        /**
         * [subject] is the note's title: a property's line is numbered after it ("[2] Arepas, time: 30 min"), as
         * the fact of what the note is about it is, not a line about the note itself.
         */
        fun of(text: String, subject: String? = null): StudiedText {
            val written = WholeLines.of(lines = text.lines())
            val own = OwnProperties.of(lines = written)
            val properties = 1 until OwnProperties.endOf(lines = written)
            val fences = FenceTracker()

            // A code block's lines are kept as they are, none a card's: "# install" in a script is no heading.
            val kept = written
                .mapIndexed { index, line ->
                    KeptLine(
                        text = line,
                        isCode = fences.read(text = line),
                        isProperty = subject != null && index in properties
                    )
                }
                .filterIndexed { index, line ->
                    index !in own && (line.isCode || !isLeftOut(line = line.text))
                }

            val tables = TableLines.of(lines = kept.map { it.text })
            val lines = mutableMapOf<Int, StudiedLine>()
            var headings = emptyList<Heading>()
            val facts = mutableListOf<Int>()

            val numbered = kept.mapIndexed { index, keptLine ->
                val line = keptLine.text
                if (!keptLine.isCode) headings = headingsAt(line = line, above = headings)
                val isRead = !keptLine.isCode && index !in tables.heads
                val sentences = if (isRead) sentencesOf(line = line) else emptyList()
                val row = tables.rows[index] ?: line
                val shown = row.trim()

                val read = StudiedLine(
                    shown = shown,
                    headings = headings.map { it.title },
                    sentences = sentences
                )

                val isFactStudied = keptLine.isProperty && isFact(line = line)
                val named = if (keptLine.isProperty) "$subject, $row" else row

                if (sentences.isNotEmpty()) lines[lines.size + 1] = read
                if (sentences.isNotEmpty() && isFactStudied) facts += lines.size
                if (sentences.isEmpty()) line else "[${lines.size}] $named"
            }

            val parallel = ParallelSections.of(
                read = lines.values.map {
                    it.headings to it.shown
                }
            )

            return StudiedText(
                text = numbered.joinToString(separator = "\n"),
                lines = lines.mapValues { (_, read) -> read.among(parallel = parallel) },
                properties = facts
            )
        }

        // A property that says a fact ("season: spring", "servings: 6"): in words or a short number, not a list's item
        // under its name, a time, a long number or an id, a link or an address alone, a yes or no, nor a class the
        // note is shown with (the review of the properties studied, 2026-12-13).
        private fun isFact(line: String): Boolean {
            val match = CardPatterns.PROPERTY.matchEntire(input = line.trim()) ?: return false
            val (name, value) = match.destructured
            val isShown = name.lowercase().startsWith(prefix = "cssclass")
            // Obsidian writes a property's links quoted, and a list of them in brackets.
            val unlinked = CardPatterns.LINK.replace(input = value, replacement = "")
            val said = CardPatterns.ADDRESS.replace(input = unlinked, replacement = "")
            val isLinkAlone = LIST_MARKS.matches(input = said)
            val isFlag = CardPatterns.isFlag(value = value)
            val isTime = TIME.containsMatchIn(input = value)
            val isSaid = WORD.containsMatchIn(input = said) || NUMBER.matches(input = value.trim())

            val isJunk =
                isShown ||
                    isLinkAlone ||
                    isFlag ||
                    isTime

            return isSaid && !isJunk
        }

        // A line of the note kept to be studied: in a code block, or among the note's own properties.
        private class KeptLine(
            val text: String,
            val isCode: Boolean,
            val isProperty: Boolean
        )

        // A heading's level and its title, without the marks that may close it ("## Rent ##").
        private class Heading(
            val level: Int,
            val title: String
        )

        // The headings [line] is under: with itself when it is a heading, after those [above] it of a higher level
        // (the code review of 2026-12-03: "# A", "### B", "### C" put C under B, as a level was skipped).
        private fun headingsAt(line: String, above: List<Heading>): List<Heading> {
            val marks = HEADING
                .find(input = line)
                ?.groupValues
                ?.get(index = 1)
                ?: return above

            val title = CLOSING
                .replace(
                    input = line.trim().drop(n = marks.length),
                    replacement = ""
                )
                .trim()

            val higher = above.filter { it.level < marks.length }
            return higher + Heading(level = marks.length, title = title)
        }

        // A line nobody studies: a card already, a task, a line that starts with a date, links and nothing else (an
        // index's way to other notes), a template's blank to fill in. The developer's review of 2026-12-03: "What is
        // the renovation budget?", "Renovation budget", of a link in Home; "¿Cuál es la renta mensual?", "[IMPORTE]
        // euros".
        private fun isLeftOut(line: String): Boolean {
            val isCard = CardFormat.isCardLine(line = line)
            val isTask = TASKS.markerIn(line = line, lineStart = 0) != null
            val isDated = DATED.containsMatchIn(input = line)
            val isIndex = LINKS_ALONE.matches(input = line)
            val isBlank = BLANK.containsMatchIn(input = line)

            return isCard ||
                isTask ||
                isDated ||
                isIndex ||
                isBlank
        }

        // The sentences of [line] a card can come from, its mark left out: none of a heading, and none too short to
        // be found in the note again; a line of short pieces only ("Dr. Paz. Sala 2. 9:00.") is one, and a short
        // fact by its name whole ("servings: 6").
        private fun sentencesOf(line: String): List<String> {
            if (HEADING.containsMatchIn(input = line)) return emptyList()

            val unmarked = MARK.replace(input = line, replacement = "")
            val written = unmarked.trim(TABLE_EDGE, ' ')

            return written
                .split(SENTENCE_END)
                .filter(CardFormat::isSentence)
                .ifEmpty {
                    listOf(written).filter { whole ->
                        CardFormat.isSentence(text = whole) || CardFormat.isNamedFact(text = whole)
                    }
                }
        }

        // A word that says something: two letters or more, not a piece of a code ("A1", "x2").
        private val WORD = Regex(pattern = "(?<![\\p{L}\\p{N}])\\p{L}{2,}(?![\\p{L}\\p{N}])")
        private val NUMBER = Regex(pattern = "\\d{1,4}(?:[.,]\\d+)?")
        private val TIME = Regex(pattern = "\\d{4}-\\d{2}-\\d{2}|\\d{1,2}:\\d{2}")
        private val LIST_MARKS = Regex(pattern = "[\\s\"',\\[\\]]*")
        private const val TABLE_EDGE = '|'
        private val TASKS = TaskFinder()
        private val HEADING = Regex(pattern = "^\\s*(#{1,6})\\s")
        private val CLOSING = Regex(pattern = "\\s+#+\\s*$")
        private val MARK =
            Regex(pattern = "^\\s*(?:>\\s*)*(?:(?:[-*+]|\\d+[.)])\\s+(?:\\[.]\\s+)?)?")
        private val SENTENCE_END = Regex(pattern = "(?<=[.!?])\\s+(?=[\\p{Lu}\\d¿¡])")

        // A line of links and what joins them, after its quote, list or table mark: "- [[Outline]]",
        // "[[Mortgage]] · [[Car Loan]]", "| [[Sprint 44]] | [[Sprint 45]] |"; an image or embed alone too.
        private val LINKS_ALONE = Regex(
            pattern = "^\\s*(?:>\\s*)*(?:(?:[-*+]|\\d+[.)]|\\|)\\s+)?" +
                "(?:${CardPatterns.LINK.pattern}(?:[\\s·,;|/–—-]|→)*)+\\s*$"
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
