package app.notekea.chat.domain.writing

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LinkPipe
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.TableRow
import app.notekea.core.notes.domain.TextFolder

/**
 * Whether a text written from notes holds a placeholder where their content should be: a line, list item or table
 * cell that is only words in brackets its [sources] do not write ("| (Insert the pros here) |", "- [Your name]").
 * "(TBD)" a note writes is the note's own text; such a text is never shown as what the notes say.
 */
internal object Placeholders {
    // Words in round or square brackets, alone: not a task box, a link, a citation or a callout ("[!note]").
    private val SLOT = Regex(pattern = "^[(\\[]\\s*([^!^()\\[\\]\\s][^()\\[\\]]*)[)\\]][.:;,]?$")

    private val INSIDE = Regex(pattern = "(?<![\\[\\]!\\w])\\[\\p{L}[^\\[\\]\\n]+](?![(\\[\\]:])")

    fun isIn(text: String, sources: List<String>): Boolean {
        val written = TextFolder.fold(text = sources.joinToString(separator = "\n"))

        return partsOf(text = text).any { part ->
            val slot = SLOT
                .matchEntire(input = part)
                ?.groupValues
                ?.get(1)
                ?.trim()

            val isWords = slot != null && slot.any { it.isLetter() }

            isWords && TextFolder.fold(text = slot.orEmpty()) !in written
        }
    }

    /**
     * The words in square brackets [text] leaves to be filled, inside a line too, that no source writes: "Plant in
     * [Sowing Month]". Not a link, a citation, a callout, a task's box nor code.
     */
    fun slotIn(text: String, sources: List<String>): String? {
        val written = TextFolder.fold(text = sources.joinToString(separator = "\n"))

        val fences = FenceTracker()

        val prose = text
            .lines()
            .filterNot { fences.read(text = it) }
            .joinToString(separator = "\n") {
                it.replace(regex = MarkdownPatterns.INLINE_CODE, replacement = "")
            }

        return INSIDE
            .findAll(input = prose)
            .map { it.value }
            .firstOrNull {
                TextFolder.fold(text = it) !in written
            }
    }

    // Each line without its marks, and each cell of a table row, trimmed: an escaped pipe and a link's stay in it.
    private fun partsOf(text: String): List<String> = text
        .lines()
        .flatMap { line ->
            // A row behind a quote's, a callout's or an item's marks is a row too: `> | (Insert here) | 2 |`.
            val cells = TableRow.rowOf(line = line)?.let { row ->
                TableRow.cellsOf(
                    line = row,
                    isClosingPipeNeeded = false,
                    linkPipe = LinkPipe.IN_CELL
                )
            }

            cells ?: listOf(LineEdit.textOf(line = line))
        }
        .map { it.trim() }
}
