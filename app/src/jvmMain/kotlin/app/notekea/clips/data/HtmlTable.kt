package app.notekea.clips.data

import app.notekea.core.domain.markdown.MarkdownSyntax
import org.jsoup.nodes.Element

/**
 * A page's table as a Markdown one: its first row the header, every row as wide as the widest, and a cell drawn over
 * several rows or columns written in each.
 */
internal object HtmlTable {
    fun of(table: Element): String {
        val rows = rowsOf(table).filter { cells ->
            cells.any { it.isNotEmpty() }
        }

        val width = rows.maxOfOrNull { it.size } ?: 0
        val isTable = rows.size >= 2 && width >= 2

        // A table of one column or one row lays a page out: its text is read as paragraphs.
        if (!isTable) {
            return rows
                .flatten()
                .filter { it.isNotEmpty() }
                .joinToString("\n\n")
        }

        val lines = rows.map { cells ->
            val padded = cells + List(width - cells.size) { "" }
            padded.joinToString(" | ", "| ", " |")
        }

        val rule = List(size = width) { MarkdownSyntax.TABLE_DIVIDER_CELL }.joinToString(
            " | ",
            "| ",
            " |"
        )

        return (listOf(lines.first(), rule) + lines.drop(1)).joinToString("\n")
    }

    private fun rowsOf(table: Element): List<List<String>> {
        val above = mutableMapOf<Int, Spanned>()

        // Where no cell starts there is no column, only a cell told to be wider than its table.
        val columns = mutableSetOf<Int>()

        val rows = table.select("tr").map { row ->
            val written = mutableListOf<String>()

            row.children().filter { it.normalName() == "th" || it.normalName() == "td" }.forEach { cell ->
                writeAbove(above, written)
                columns += written.size
                val spanned = Spanned(cellOf(cell), spanOf(cell, "rowspan") - 1)

                repeat(spanOf(cell, "colspan")) {
                    above[written.size] = spanned
                    written += spanned.text
                }
            }

            written.also { writeAbove(above, it) }
        }

        return rows.map { cells -> cells.filterIndexed { column, _ -> column in columns } }
    }

    // The cells of the rows above that reach down to this one, up to the next free column.
    private fun writeAbove(above: MutableMap<Int, Spanned>, written: MutableList<String>) {
        while (true) {
            val spanned = above[written.size]?.takeIf { it.rowsLeft > 0 } ?: return
            above[written.size] = spanned.copy(rowsLeft = spanned.rowsLeft - 1)
            written += spanned.text
        }
    }

    private fun spanOf(cell: Element, side: String): Int = cell.attr(side).toIntOrNull()?.coerceIn(1, MOST_SPANNED) ?: 1

    private fun cellOf(cell: Element): String = HtmlInline
        .of(node = cell)
        .replace("|", "\\|")

    private data class Spanned(val text: String, val rowsLeft: Int)

    // As HTML limits a cell's columns.
    private const val MOST_SPANNED = 1000
}
