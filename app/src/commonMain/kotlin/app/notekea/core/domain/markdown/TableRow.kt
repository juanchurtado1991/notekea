package app.notekea.core.domain.markdown

/**
 * A table's row as the editor reads it: a line between pipes (after an indent, if any), cut at every pipe that is not
 * escaped (`\|`) nor inside a wiki link (`[[a|b]]`), so every reader of a table finds the same cells.
 */
object TableRow {
    private const val ESCAPE = '\\'
    private const val PIPE = '|'
    private const val MIN_PIPES = 2

    /** Where each cell of [line] is, between its pipes, spaces included; null when [line] is not a row. */
    fun cellRanges(line: String): List<IntRange>? {
        val row = line.trimEnd()

        val start = row.indexOfFirst {
            it != ' ' && it != '\t'
        }

        val pipes = row.indices.filter {
            row[it] == PIPE && row.getOrNull(index = it - 1) != ESCAPE
        }

        val isRow =
            pipes.size >= MIN_PIPES &&
                pipes.first() == start &&
                pipes.last() == row.lastIndex

        val hasLinkPipe = MarkdownPatterns.WIKI_LINK.findAll(input = row).any { link ->
            pipes.any {
                it in link.range
            }
        }

        if (!isRow || hasLinkPipe) return null

        return pipes.zipWithNext { open, close ->
            open + 1 until close
        }
    }

    /** Whether [line] is the row under a table's header that lines its columns up: `| --- | :-: |`. */
    fun isDelimiterRow(line: String): Boolean = cellsOf(line = line)?.all {
        TableAlignment.of(delimiterCell = it) != null
    } == true

    /** The cells of [line], trimmed; null when it is not a row. */
    fun cellsOf(line: String): List<String>? = cellRanges(line = line)?.map {
        line.substring(range = it).trim()
    }
}
