package app.notekea.core.domain.markdown

/**
 * A table row cut at every pipe that is neither escaped (`\|`) nor inside a wiki link, so every reader finds the same
 * cells.
 */
object TableRow {
    private const val ESCAPE = '\\'
    private const val PIPE = '|'
    private const val MIN_PIPES = 2

    /**
     * Each cell's range between its pipes, spaces included; null when [line] is no row. With [isClosingPipeNeeded]
     * false the closing pipe may be left out, as GFM allows; [linkPipe] says how a wiki link's pipe is read.
     */
    fun cellRanges(
        line: String,
        isClosingPipeNeeded: Boolean = true,
        linkPipe: LinkPipe = LinkPipe.NO_ROW
    ): List<IntRange>? {
        val row = line.trimEnd()

        val start = row.indexOfFirst {
            it != ' ' && it != '\t'
        }

        val allPipes = pipesOf(row)

        val linkPipes = linkPipesOf(row, allPipes)

        val pipes = allPipes - linkPipes.toSet()

        val isClosed = pipes.size >= MIN_PIPES && pipes.last() == row.lastIndex

        val isRow = pipes.firstOrNull() == start && (isClosed || !isClosingPipeNeeded)

        val isLinkRefused = linkPipes.isNotEmpty() && linkPipe == LinkPipe.NO_ROW
        if (!isRow || isLinkRefused) return null

        val bounds = if (isClosed) pipes else pipes + row.length

        return bounds.zipWithNext { open, close ->
            open + 1 until close
        }
    }

    // Which of [pipes] are inside a wiki link of [row]: `[[Plan|Draft]]`.
    private fun linkPipesOf(row: String, pipes: List<Int>): List<Int> {
        if (pipes.isEmpty()) return emptyList()

        val links = MarkdownPatterns.WIKI_LINK
            .findAll(input = row)
            .map { it.range }
            .toList()

        return pipes.filter { pipe ->
            links.any {
                pipe in it
            }
        }
    }

    /** Whether [line] is the delimiter row under a header: `| --- | :-: |`. */
    fun isDelimiterRow(line: String, isClosingPipeNeeded: Boolean = true): Boolean = cellsOf(
        line = line,
        isClosingPipeNeeded = isClosingPipeNeeded
    )?.all {
        TableAlignment.of(delimiterCell = it) != null
    } == true

    /** [cells] as a row: `| Rent | 870 |`. */
    fun written(cells: List<String>): String = cells.joinToString(
        MarkdownSyntax.TABLE_CELL_SEPARATOR,
        MarkdownSyntax.TABLE_ROW_START,
        MarkdownSyntax.TABLE_ROW_END
    )

    /** Trimmed; null when [line] is not a row. */
    fun cellsOf(
        line: String,
        isClosingPipeNeeded: Boolean = true,
        linkPipe: LinkPipe = LinkPipe.NO_ROW
    ): List<String>? = cellRanges(
        line,
        isClosingPipeNeeded,
        linkPipe
    )?.map { line.substring(it).trim() }

    /**
     * The row in [line] past a quote's, a callout's or a list item's marks, from its first pipe; null when none opens
     * there.
     */
    fun rowOf(line: String): String? = line
        .substring(startIndex = LineMarks.of(line).itemTextStart)
        .takeIf { opensRow(it) }

    /** Where the pipe that closes [line]'s last cell is, past a quote's or a list item's marks; null when none does. */
    fun closingPipeOf(line: String): Int? {
        val row = rowOf(line) ?: return null
        val last = cellRanges(row, linkPipe = LinkPipe.IN_CELL)?.lastOrNull() ?: return null
        return line.length - row.length + last.last + 1
    }

    /** Every `|` but an escaped one (`\|`). */
    fun pipesOf(row: String): List<Int> = row.indices.filter {
        row[it] == PIPE && row.getOrNull(index = it - 1) != ESCAPE
    }

    /** Whether the line starting at [start] opens with a table's pipe. */
    fun opensRow(text: CharSequence, start: Int = 0): Boolean = text.getOrNull(index = start) == PIPE

    /** Whether [line] opens with a pipe and does not close with one. */
    fun isCut(line: String): Boolean {
        val row = line.trim()
        return row.startsWith(PIPE) && !row.endsWith(PIPE)
    }

    /** `| Rent | 870 |` is `Rent | 870`. */
    fun withoutEdges(line: String): String = line.trim(PIPE, ' ')

    /** `| Rent | 870 |` is `Rent, 870` by `", "`. */
    fun cellsJoined(line: String, separator: String): String = CELL_EDGE.replace(
        withoutEdges(line),
        separator
    )

    private val CELL_EDGE = Regex("\\s*\\|\\s*")
}
