package app.notekea.feature.documents.presentation

import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.common.markdown.TableRow

data class DocumentBlock(
    val text: String,
    val range: IntRange,
    val level: Int = 0,
    val isTableRow: Boolean = false
) {
    companion object {
        fun of(text: String): List<DocumentBlock> {
            val blocks = mutableListOf<DocumentBlock>()
            var offset = 0

            text.split("\n").forEach { line ->
                val range = offset until offset + line.length
                offset += line.length + 1
                // A rule with no closing pipe (`| --- | ---`) is one too, as GFM writes it.
                val isRule = TableRow.isDelimiterRow(line, false)
                val isSkipped = line.isBlank() || isRule
                if (isSkipped) return@forEach

                val heading = MarkdownSyntax.HEADING.matchEntire(line)

                val cells = TableRow.cellsOf(line)

                blocks += when {
                    heading != null -> {
                        DocumentBlock(
                            heading.groupValues[2],
                            range,
                            heading.groupValues[1].length
                        )
                    }

                    cells != null -> {
                        DocumentBlock(
                            cells.joinToString("   "),
                            range,
                            isTableRow = true
                        )
                    }

                    else -> {
                        DocumentBlock(line, range)
                    }
                }
            }

            return blocks
        }
    }
}
