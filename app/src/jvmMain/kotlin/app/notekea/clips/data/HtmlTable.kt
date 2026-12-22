package app.notekea.clips.data

import app.notekea.core.domain.markdown.MarkdownSyntax
import org.jsoup.nodes.Element

/** A page's table as a Markdown one: its first row the header, every row as wide as the widest. */
internal object HtmlTable {
    fun of(table: Element): String {
        val rows = table
            .select("tr")
            .map { row ->
                row
                    .children()
                    .filter {
                        it.normalName() == "th" || it.normalName() == "td"
                    }.map { cellOf(it) }
            }.filter { cells ->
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

    private fun cellOf(cell: Element): String = HtmlInline
        .of(node = cell)
        .replace("|", "\\|")
}
