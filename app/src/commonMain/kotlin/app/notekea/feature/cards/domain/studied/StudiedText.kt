package app.notekea.feature.cards.domain.studied

import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.common.markdown.TableRow
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.frontmatter.PropertyKeys
import app.notekea.core.notes.domain.tasks.TaskFinder
import app.notekea.feature.cards.domain.format.CardFormat
import app.notekea.feature.cards.domain.format.CardPatterns

internal class StudiedText private constructor(
    val text: String,
    private val lines: Map<Int, StudiedLine>,
    /** The numbers of the note's own properties' lines ("[2] Garden plan, season: spring"), each a fact of it. */
    val properties: List<Int> = emptyList()
) {
    fun lineOf(number: Int): StudiedLine? = lines[number]

    companion object {
        fun of(text: String, subject: String? = null): StudiedText {
            val written = WholeLines.of(text.lines())
            val own = OwnProperties.of(written)
            val properties = 1 until OwnProperties.endOf(written)
            val fences = FenceTracker()

            val kept = written
                .mapIndexed { index, line ->
                    KeptLine(
                        line,
                        fences.read(line),
                        subject != null && index in properties
                    )
                }.filterIndexed { index, line ->
                    index !in own && (line.isCode || !isLeftOut(line.text))
                }

            val tables = TableLines.of(kept.map { it.text })
            val lines = mutableMapOf<Int, StudiedLine>()
            var headings = emptyList<Heading>()
            val facts = mutableListOf<Int>()

            val numbered = kept.mapIndexed { index, keptLine ->
                val line = keptLine.text
                if (!keptLine.isCode) headings = headingsAt(line, headings)
                val isRead = !keptLine.isCode && index !in tables.heads
                val sentences = if (isRead) sentencesOf(line) else emptyList()
                val row = tables.rows[index] ?: line
                val shown = row.trim()

                val read = StudiedLine(
                    shown,
                    headings.map { it.title },
                    sentences
                )

                val isFactStudied = keptLine.isProperty && isFact(line)
                val named = if (keptLine.isProperty) "$subject, $row" else row

                if (sentences.isNotEmpty()) lines[lines.size + 1] = read
                if (sentences.isNotEmpty() && isFactStudied) facts += lines.size
                if (sentences.isEmpty()) line else "[${lines.size}] $named"
            }

            val parallel = ParallelSections.of(
                lines.values.map {
                    it.headings to it.shown
                }
            )

            return StudiedText(
                numbered.joinToString("\n"),
                lines.mapValues { (_, read) -> read.among(parallel) },
                facts
            )
        }

        private fun isFact(line: String): Boolean {
            val match = PropertyKeys.LINE.matchEntire(line.trim()) ?: return false
            val (name, value) = match.destructured
            val isShown = name.lowercase().startsWith("cssclass")
            val said = CardPatterns.saidOf(value)
            val isLinkAlone = LIST_MARKS.matches(said)
            val isFlag = CardPatterns.isFlag(value)
            val isTime = TIME.containsMatchIn(value)
            val isSaid = WORD.containsMatchIn(said) || NUMBER.matches(value.trim())

            val isJunk =
                isShown ||
                    isLinkAlone ||
                    isFlag ||
                    isTime

            return isSaid && !isJunk
        }

        private class KeptLine(
            val text: String,
            val isCode: Boolean,
            val isProperty: Boolean
        )

        private class Heading(val level: Int, val title: String)

        private fun headingsAt(line: String, above: List<Heading>): List<Heading> {
            val marks = LineMarks.of(line)
            if (!marks.isSectionHeading) return above
            val higher = above.filter { it.level < marks.headingLevel }
            return higher + Heading(marks.headingLevel, marks.headingTitle)
        }

        private fun isLeftOut(line: String): Boolean {
            val isCard = CardFormat.isCardLine(line)
            val isTask = TASKS.markerIn(line = line, lineStart = 0) != null
            val said = LineMarks.of(line).text
            val isDated = DATED.containsMatchIn(said)
            val isIndex = LINKS_ALONE.matches(said)
            val isBlank = BLANK.containsMatchIn(line)

            return isCard ||
                isTask ||
                isDated ||
                isIndex ||
                isBlank
        }

        private fun sentencesOf(line: String): List<String> {
            val marks = LineMarks.of(line)
            if (marks.isSectionHeading) return emptyList()

            val written = TableRow.withoutEdges(marks.text)

            return written
                .split(SENTENCE_END)
                .filter(CardFormat::isSentence)
                .ifEmpty {
                    listOf(written).filter { whole ->
                        CardFormat.isSentence(whole) || CardFormat.isNamedFact(whole)
                    }
                }
        }

        private val WORD = Regex("(?<![\\p{L}\\p{N}])\\p{L}{2,}(?![\\p{L}\\p{N}])")
        private val NUMBER = Regex("\\d{1,4}(?:[.,]\\d+)?")
        private val TIME = Regex("${CalendarDate.ISO_PATTERN}|\\d{1,2}:\\d{2}")
        private val LIST_MARKS = Regex("[\\s\"',\\[\\]]*")
        private val TASKS = TaskFinder()
        private val SENTENCE_END = Regex("(?<=[.!?])\\s+(?=[\\p{Lu}\\d¿¡])")

        private val LINKS_ALONE = MarkdownPatterns.linksAlone("[\\s·,;|/–—-]|→")

        private val BLANK = Regex("(?<!\\[)\\[\\p{Lu}[\\p{Lu} _-]{2,}](?![\\](])|\\{\\{[^}]+}}")

        private val DATED = Regex("^[*_\\[]*(?:${CalendarDate.ISO_PATTERN}|\\d{1,2}/\\d{1,2}/\\d{2,4})(?!\\d)")
    }
}
