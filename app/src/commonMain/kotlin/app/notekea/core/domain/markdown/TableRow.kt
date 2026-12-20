package app.notekea.core.domain.markdown

/**
 * A table's row as the editor reads it: a line between pipes (after an indent, if any), cut at every pipe that is not
 * escaped (`\|`) nor inside a wiki link (`[[a|b]]`), so every reader of a table finds the same cells.
 */
object TableRow {
    private const val ESCAPE = '\\'
    private const val PIPE = '|'
    private const val MIN_PIPES = 2

    // All a delimiter row may hold: pipes, dashes, colons and blanks.
    private const val DELIMITER_CHARS = "|-: \t"

    // No table open while walking down the rows: no row's indent is below it.
    private const val NO_TABLE = -1

    /**
     * Where each cell of [line] is, between its pipes, spaces included; null when it is no row. With
     * [isClosingPipeNeeded] false a row may leave its closing pipe out, as GFM allows (`| Rent | 870`); [linkPipe]
     * says how a wiki link's pipe is read (`| [[a|b]] | 2 |`): no row for the editor, by default ([LinkPipe]).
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

        val allPipes = pipesOf(row = row)

        val linkPipes = if (linkPipe == LinkPipe.CUT) {
            emptyList()
        } else {
            linkPipesOf(row = row, pipes = allPipes)
        }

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

    /** Whether [line] is the row under a table's header that lines its columns up: `| --- | :-: |`. */
    fun isDelimiterRow(line: String, isClosingPipeNeeded: Boolean = true): Boolean = cellsOf(
        line = line,
        isClosingPipeNeeded = isClosingPipeNeeded
    )?.all {
        TableAlignment.of(delimiterCell = it) != null
    } == true

    /** The cells of [line], trimmed; null when it is not a row ([cellRanges]). */
    fun cellsOf(
        line: String,
        isClosingPipeNeeded: Boolean = true,
        linkPipe: LinkPipe = LinkPipe.NO_ROW
    ): List<String>? = cellRanges(
        line = line,
        isClosingPipeNeeded = isClosingPipeNeeded,
        linkPipe = linkPipe
    )?.map { line.substring(range = it).trim() }

    /**
     * The row [line] holds past a quote's, a callout's or a list item's marks (`> | a | 2 |`, `- | a | 2 |`), from
     * its first pipe; null when no row opens there.
     */
    fun rowOf(line: String): String? = line
        .substring(startIndex = LineMarks.of(line = line).itemTextStart)
        .takeIf { opensRow(text = it) }

    /** Where [row]'s pipes are, those a cell ends at: every `|` but an escaped one (`\|`). */
    fun pipesOf(row: String): List<Int> = row.indices.filter {
        row[it] == PIPE && row.getOrNull(index = it - 1) != ESCAPE
    }

    /** Whether the line of [text] that starts at [start] opens with a table's pipe, as the editor starts a row. */
    fun opensRow(text: CharSequence, start: Int = 0): Boolean =
        text.getOrNull(index = start) == PIPE

    /**
     * Whether the first of [linesUp], a line and the paragraph's lines above it, nearest first, is in a table, as GFM
     * reads one: a header over a delimiter row of as many cells (a link's pipe cuts a cell there, [LinkPipe.CUT]), and
     * the rows under them. A header on a list item's line (`- | a | b |`) holds only rows indented to its words.
     */
    fun isInTable(linesUp: Sequence<String>): Boolean {
        val rows = rowsUp(linesUp = linesUp).asReversed()
        var floor = NO_TABLE

        for (index in rows.indices) {
            val row = rows[index]
            if (row.indent < floor) floor = NO_TABLE
            val isHeader = floor == NO_TABLE && isHeaderAt(rows = rows, index = index)
            if (isHeader) floor = row.floor
        }

        return floor != NO_TABLE
    }

    // The rows right above and at the first of [linesUp], nearest first, up to a list item's line that opens one.
    private fun rowsUp(linesUp: Sequence<String>): List<WalkedRow> {
        val rows = mutableListOf<WalkedRow>()

        for (line in linesUp) {
            val indent = line.length - line.trimStart().length

            if (opensRow(text = line, start = indent)) {
                rows += WalkedRow(text = line, indent = indent, floor = 0)
                continue
            }

            val marks = LineMarks.of(line = line)
            val isItemRow = marks.isListItem && opensRow(text = marks.text)

            if (isItemRow) {
                rows += WalkedRow(
                    text = marks.text,
                    indent = marks.textStart,
                    floor = marks.textStart
                )
            }

            break
        }

        return rows
    }

    // Whether the row at [index] of [rows], top first, is a table's header: a delimiter row of as many cells under it.
    private fun isHeaderAt(rows: List<WalkedRow>, index: Int): Boolean {
        val header = rows[index]
        val delimiter = rows.getOrNull(index = index + 1) ?: return false

        val isLining =
            delimiter.indent >= header.floor &&
                delimiter.text.all { it in DELIMITER_CHARS } &&
                isDelimiterRow(line = delimiter.text, isClosingPipeNeeded = false)

        return isLining && gfmCellsOf(row = header.text) == gfmCellsOf(row = delimiter.text)
    }

    private fun gfmCellsOf(row: String): Int? = cellRanges(
        line = row,
        isClosingPipeNeeded = false,
        linkPipe = LinkPipe.CUT
    )?.size

    /** Whether [line] is a row cut before its end: it opens with a pipe and does not close with one. */
    fun isCut(line: String): Boolean {
        val row = line.trim()
        return row.startsWith(char = PIPE) && !row.endsWith(char = PIPE)
    }

    /** [line] without a row's outer pipes and the blanks around them: `| Rent | 870 |` is `Rent | 870`. */
    fun withoutEdges(line: String): String = line.trim(PIPE, ' ')

    /** [line]'s cells joined by [separator], as words read a row: `| Rent | 870 |` is `Rent, 870` by `", "`. */
    fun cellsJoined(line: String, separator: String): String = CELL_EDGE.replace(
        input = withoutEdges(line = line),
        replacement = separator
    )

    private val CELL_EDGE = Regex(pattern = "\\s*\\|\\s*")

    // A row met walking up a table ([isInTable]): its text, its indent, and the least indent of the rows under it.
    private data class WalkedRow(
        val text: String,
        val indent: Int,
        val floor: Int
    )
}
