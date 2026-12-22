package app.notekea.chat.domain.writing

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LinkPipe
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.TableRow
import app.notekea.core.notes.domain.TextFolder

/**
 * Whether a text written from notes holds a placeholder for their content: a line, list item or table cell of only
 * bracketed words its [sources] do not write ("- [Your name]").
 */
internal object Placeholders {
    // Words in round or square brackets, alone: not a task box, a link, a citation or a callout ("[!note]").
    private val SLOT = Regex("^[(\\[]\\s*([^!^()\\[\\]\\s][^()\\[\\]]*)[)\\]][.:;,]?$")

    private val INSIDE = Regex("(?<![\\[\\]!\\w])\\[\\p{L}[^\\[\\]\\n]+](?![(\\[\\]:])")

    fun isIn(text: String, sources: List<String>): Boolean {
        val written = TextFolder.fold(sources.joinToString("\n"))

        return partsOf(text = text).any { part ->
            val slot = SLOT
                .matchEntire(part)
                ?.groupValues
                ?.get(1)
                ?.trim()

            val isWords = slot != null && slot.any { it.isLetter() }

            isWords && TextFolder.fold(text = slot.orEmpty()) !in written
        }
    }

    /**
     * The bracketed words [text] leaves to fill that no source writes ("Plant in [Sowing Month]"); never a link,
     * citation, callout, task box or code.
     */
    fun slotIn(text: String, sources: List<String>): String? {
        val written = TextFolder.fold(sources.joinToString("\n"))

        val fences = FenceTracker()

        val prose = text
            .lines()
            .filterNot { fences.read(it) }
            .joinToString("\n") {
                it.replace(MarkdownPatterns.INLINE_CODE, "")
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
            val cells = TableRow.rowOf(line)?.let { row ->
                TableRow.cellsOf(
                    row,
                    false,
                    LinkPipe.IN_CELL
                )
            }

            cells ?: listOf(LineEdit.textOf(line))
        }.map { it.trim() }
}
