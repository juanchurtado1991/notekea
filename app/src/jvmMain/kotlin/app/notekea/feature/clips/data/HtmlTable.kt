package app.notekea.feature.clips.data

import app.notekea.core.common.markdown.MarkdownSyntax
import org.jsoup.nodes.Element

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
