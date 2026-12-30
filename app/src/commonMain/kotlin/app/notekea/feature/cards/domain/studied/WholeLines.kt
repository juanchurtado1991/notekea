package app.notekea.feature.cards.domain.studied

import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownBlocks
import app.notekea.core.common.markdown.MarkdownSyntax

internal object WholeLines {
    fun of(lines: List<String>): List<String> = paragraphsOf(lines = lines).flatMap(::whole)

    private fun paragraphsOf(lines: List<String>): List<List<String>> {
        val fences = FenceTracker()
        val textStart = OwnProperties.endOf(lines)
        val groups = mutableListOf<MutableList<String>>()
        var isOpen = false

        lines.forEachIndexed { index, line ->
            val isCode = fences.read(line)
            val isWritten = index >= textStart && !isCode
            val marks = LineMarks.of(line)
            val isProse = isWritten && !isApart(line, marks)

            val startsOne =
                !isOpen ||
                    marks.quoteDepth > 0 ||
                    marks.isListItem

            if (isProse && !startsOne) groups.last() += line else groups += mutableListOf(line)
            isOpen = isProse
        }

        return groups
    }

    // Paragraphs narrower than any editor wraps keep their line endings, unless prose stopped mid-sentence.
    private fun whole(paragraph: List<String>): List<String> {
        val width = paragraph.maxOf { it.trimEnd().length }
        val isWrapped = width >= NARROWEST

        val isProse = paragraph.any(::endsSentence)

        return paragraph
            .zipWithNext()
            .fold(listOf(paragraph.first())) { whole, (line, next) ->
                val text = next.trim()
                val word = text.substringBefore(' ')
                val isAtWidth = isWrapped && line.trimEnd().length + 1 + word.length > width
                val isCut = isAtWidth || (isProse && goesOn(line, text))
                val joined = "${whole.last().trimEnd()} $text"
                if (isCut) whole.dropLast(n = 1) + joined else whole + next
            }
    }

    private fun goesOn(line: String, next: String): Boolean {
        val isBroken = MarkdownBlocks.endsInHardBreak(line) || BREAK_TAG.containsMatchIn(line)

        val isField = FIELD in line || FIELD in next
        val last = line.trimEnd().lastOrNull() ?: return false
        val isOpen = last !in SENTENCE_ENDS && last !in CLAUSE_ENDS

        return !isBroken &&
            !isField &&
            isOpen &&
            next.firstOrNull()?.isLowerCase() == true
    }

    private fun isApart(line: String, marks: LineMarks): Boolean =
        line.isBlank() ||
            marks.isHeading ||
            marks.isTableRow ||
            MarkdownSyntax.RULE_LINE.matches(line)

    private fun endsSentence(line: String): Boolean {
        val last = line.trimEnd().lastOrNull() ?: return false
        return last in SENTENCE_ENDS
    }

    private const val SENTENCE_ENDS = ".!?"
    private const val CLAUSE_ENDS = ":;"
    private const val FIELD = "::"

    private val BREAK_TAG = Regex("<br\\s*/?>$")

    private const val NARROWEST = 60
}
