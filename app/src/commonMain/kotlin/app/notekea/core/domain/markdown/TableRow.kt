package app.notekea.core.domain.markdown

/**
 * A table's row as the editor reads it: a line between pipes (after an indent, if any), cut at every pipe that is not
 * escaped (`\|`) nor inside a wiki link (`[[a|b]]`), so every reader of a table finds the same cells.
 */
object TableRow {
    private const val ESCAPE = '\\'
    private const val PIPE = '|'
    private const val MIN_PIPES = 2

    /**
     * Where each cell of [line] is, between its pipes, spaces included; null when [line] is not a row. The editor's
     * row closes with a pipe; with [isClosingPipeNeeded] false, as GFM allows, a row may leave it out
     * (`| Rent | 870`), and its last cell runs to the line's end.
     */
    fun cellRanges(line: String, isClosingPipeNeeded: Boolean = true): List<IntRange>? {
        val row = line.trimEnd()

        val start = row.indexOfFirst {
            it != ' ' && it != '\t'
        }

        val pipes = row.indices.filter {
            row[it] == PIPE && row.getOrNull(index = it - 1) != ESCAPE
        }

        val isClosed = pipes.size >= MIN_PIPES && pipes.last() == row.lastIndex

        val isRow = pipes.firstOrNull() == start && (isClosed || !isClosingPipeNeeded)

        val hasLinkPipe = MarkdownPatterns.WIKI_LINK.findAll(input = row).any { link ->
            pipes.any {
                it in link.range
            }
        }

        if (!isRow || hasLinkPipe) return null

        val bounds = if (isClosed) pipes else pipes + row.length

        return bounds.zipWithNext { open, close ->
            open + 1 until close
        }
    }

    /** Whether [line] is the row under a table's header that lines its columns up: `| --- | :-: |`. */
    fun isDelimiterRow(line: String, isClosingPipeNeeded: Boolean = true): Boolean = cellsOf(
        line = line,
        isClosingPipeNeeded = isClosingPipeNeeded
    )?.all {
        TableAlignment.of(delimiterCell = it) != null
    } == true

    /** The cells of [line], trimmed; null when it is not a row ([cellRanges]). */
    fun cellsOf(line: String, isClosingPipeNeeded: Boolean = true): List<String>? = cellRanges(
        line = line,
        isClosingPipeNeeded = isClosingPipeNeeded
    )?.map { line.substring(range = it).trim() }
}
