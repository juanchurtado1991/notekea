package app.notekea.documents.presentation

import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.markdown.TableRow

/**
 * A block of a document's text as the viewer shows it: a paragraph, a heading of [level] (1 to 6; 0 for none) or a
 * table row, and the [range] of the text it covers, so a cited passage is marked where it is.
 */
data class DocumentBlock(
    val text: String,
    val range: IntRange,
    val level: Int = 0,
    val isTableRow: Boolean = false
) {
    companion object {
        /** The blocks of [text]: one per paragraph or line of a list or table; a table's rule line left out. */
        fun of(text: String): List<DocumentBlock> {
            val blocks = mutableListOf<DocumentBlock>()
            var offset = 0

            text.split("\n").forEach { line ->
                val range = offset until offset + line.length
                offset += line.length + 1
                // A rule with no closing pipe (`| --- | ---`) is one too, as GFM writes it.
                val isRule = TableRow.isDelimiterRow(line = line, isClosingPipeNeeded = false)
                val isSkipped = line.isBlank() || isRule
                if (isSkipped) return@forEach

                val heading = MarkdownSyntax.HEADING.matchEntire(input = line)

                val cells = TableRow.cellsOf(line = line)

                blocks += when {
                    heading != null -> {
                        DocumentBlock(
                            text = heading.groupValues[2],
                            range = range,
                            level = heading.groupValues[1].length
                        )
                    }

                    cells != null -> {
                        DocumentBlock(
                            text = cells.joinToString(separator = "   "),
                            range = range,
                            isTableRow = true
                        )
                    }

                    else -> {
                        DocumentBlock(text = line, range = range)
                    }
                }
            }

            return blocks
        }
    }
}
