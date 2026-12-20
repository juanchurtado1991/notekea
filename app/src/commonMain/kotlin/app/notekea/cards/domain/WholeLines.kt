package app.notekea.cards.domain

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownBlocks
import app.notekea.core.domain.markdown.MarkdownSyntax

/**
 * A note's lines with each paragraph an editor cut at its width whole again: a card's writer reads one line, and
 * "Her housing reporting has run in The Dublin" is half a sentence. A line was cut where the next one's first word
 * would not have fitted in it.
 */
internal object WholeLines {
    /** [lines] with every line cut at its paragraph's width joined to the one it goes on in. */
    fun of(lines: List<String>): List<String> = paragraphsOf(lines = lines).flatMap(::whole)

    // [lines] in groups: a paragraph's lines together, any other line alone. Code and the note's properties are no
    // paragraph, and a line with a mark of its own (a quote, an item of a list) starts one.
    private fun paragraphsOf(lines: List<String>): List<List<String>> {
        val fences = FenceTracker()
        val textStart = OwnProperties.endOf(lines = lines)
        val groups = mutableListOf<MutableList<String>>()
        var isOpen = false

        lines.forEachIndexed { index, line ->
            val isCode = fences.read(text = line)
            val isWritten = index >= textStart && !isCode
            val marks = LineMarks.of(line = line)
            val isProse = isWritten && !isApart(line = line, marks = marks)

            val startsOne =
                !isOpen ||
                    marks.quoteDepth > 0 ||
                    marks.isListItem

            if (isProse && !startsOne) groups.last() += line else groups += mutableListOf(line)
            isOpen = isProse
        }

        return groups
    }

    // A [paragraph] with its lines cut at the width joined; one narrower than any editor wraps is as its writer
    // ended each line ("Inicio: 01/11/2022" over "Fin: 31/10/2027"), unless it is prose stopped mid-sentence.
    private fun whole(paragraph: List<String>): List<String> {
        val width = paragraph.maxOf { it.trimEnd().length }
        val isWrapped = width >= NARROWEST

        // Prose ends a sentence somewhere: a list written a line an item ("harina de maíz", "agua") never does.
        val isProse = paragraph.any(::endsSentence)

        return paragraph
            .zipWithNext()
            .fold(initial = listOf(paragraph.first())) { whole, (line, next) ->
                val text = next.trim()
                val word = text.substringBefore(delimiter = ' ')
                val isAtWidth = isWrapped && line.trimEnd().length + 1 + word.length > width
                val isCut = isAtWidth || (isProse && goesOn(line = line, next = text))
                val joined = "${whole.last().trimEnd()} $text"
                if (isCut) whole.dropLast(n = 1) + joined else whole + next
            }
    }

    // A line with no mark that ends a sentence, over one starting in lowercase, stops mid-sentence whatever its
    // width: a PDF's column cuts "cronogramas de todos los" from "proyectos". Not a line its
    // writer broke on purpose, nor a field or a card ("autor:: Frank Herbert", "q::a").
    private fun goesOn(line: String, next: String): Boolean {
        val isBroken =
            MarkdownBlocks.endsInHardBreak(line = line) || BREAK_TAG.containsMatchIn(input = line)

        val isField = FIELD in line || FIELD in next
        val last = line.trimEnd().lastOrNull() ?: return false
        val isOpen = last !in SENTENCE_ENDS && last !in CLAUSE_ENDS

        return !isBroken &&
            !isField &&
            isOpen &&
            next.firstOrNull()?.isLowerCase() == true
    }

    // A line no paragraph goes through: a blank one, a heading, a table's row, a rule.
    private fun isApart(line: String, marks: LineMarks): Boolean =
        line.isBlank() ||
            marks.isHeading ||
            marks.isTableRow ||
            MarkdownSyntax.RULE_LINE.matches(input = line)

    private fun endsSentence(line: String): Boolean {
        val last = line.trimEnd().lastOrNull() ?: return false
        return last in SENTENCE_ENDS
    }

    private const val SENTENCE_ENDS = ".!?"
    private const val CLAUSE_ENDS = ":;"
    private const val FIELD = "::"

    // A break its writer put as HTML; Markdown's own, two spaces or a backslash, is core's.
    private val BREAK_TAG = Regex(pattern = "<br\\s*/?>$")

    // No editor wraps text narrower than this: lines that short were ended by their writer.
    private const val NARROWEST = 60
}
