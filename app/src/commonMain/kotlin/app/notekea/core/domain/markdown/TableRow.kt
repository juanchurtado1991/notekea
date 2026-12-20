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
     * reads one ([tableRowsUp]).
     */
    fun isInTable(
        linesUp: Sequence<String>
    ): Boolean = tableRowsUp(linesUp = linesUp).firstOrNull() == true

    /**
     * For the first of [linesUp] and each row right above it, nearest first, whether it is in a table, as GFM reads
     * one: a header over a delimiter row of as many cells (a link's pipe cuts a cell there, [LinkPipe.CUT]), and the
     * rows under them, indented at least to the words of the list item that holds the header. One pass.
     */
    fun tableRowsUp(linesUp: Sequence<String>): List<Boolean> {
        val above = LinesAbove(lines = linesUp.iterator())
        val rows = rowsUp(above = above).asReversed()
        val inTable = MutableList(size = rows.size) { false }
        var floor = NO_TABLE

        for (index in rows.indices) {
            if (rows[index].indent < floor) floor = NO_TABLE
            if (floor == NO_TABLE) floor = headerFloorAt(rows = rows, index = index, above = above)
            inTable[index] = floor != NO_TABLE
        }

        return inTable.asReversed()
    }

    // The rows at the first of [above]'s lines and right above it, nearest first, one a line, up to a list item's
    // line that opens one.
    private fun rowsUp(above: LinesAbove): List<WalkedRow> {
        val rows = mutableListOf<WalkedRow>()

        while (true) {
            val line = above.at(index = rows.size) ?: break
            val indent = indentOf(line = line)

            if (opensRow(text = line, start = indent)) {
                rows += WalkedRow(line = line, text = line, indent = indent, floor = null)
                continue
            }

            val marks = LineMarks.of(line = line)
            val isItemRow = marks.isListItem && opensRow(text = marks.text)

            if (isItemRow) {
                rows += WalkedRow(
                    line = line,
                    text = marks.text,
                    indent = marks.textStart,
                    floor = marks.textStart
                )
            }

            break
        }

        return rows
    }

    // The least indent of the rows of a table whose header is the row at [index] of [rows], top first; [NO_TABLE]
    // when it is no header: a delimiter row of as many cells must be under it.
    private fun headerFloorAt(rows: List<WalkedRow>, index: Int, above: LinesAbove): Int {
        val header = rows[index]
        val delimiter = rows.getOrNull(index = index + 1) ?: return NO_TABLE

        val isLining =
            delimiter.text.all { it in DELIMITER_CHARS } &&
                isDelimiterRow(line = delimiter.text, isClosingPipeNeeded = false) &&
                gfmCellsOf(row = header.text) == gfmCellsOf(row = delimiter.text)

        if (!isLining) return NO_TABLE

        val rowsAbove = rows
            .subList(fromIndex = 0, toIndex = index)
            .asReversed()
            .map { it.line }

        val linesUp = rowsAbove.asSequence() + above.from(index = rows.size)
        val floor = header.floor ?: itemFloorOf(indent = header.indent, linesUp = linesUp)
        return if (delimiter.indent >= floor) floor else NO_TABLE
    }

    // The words' indent of the list item that holds a header indented by [indent]: the first of [linesUp] less
    // indented than it, blank lines passed (`- item⏎⏎  | a | b |`); 0 when no item holds it.
    private fun itemFloorOf(indent: Int, linesUp: Sequence<String>): Int {
        if (indent == 0) return 0

        val holder = linesUp.firstOrNull {
            it.isNotBlank() && indentOf(line = it) < indent
        } ?: return 0

        val marks = LineMarks.of(line = holder)
        val isHolding = marks.isListItem && marks.textStart <= indent
        return if (isHolding) marks.textStart else 0
    }

    private fun indentOf(line: String): Int = line.length - line.trimStart().length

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

    // A row met walking up a table ([tableRowsUp]): its line, its text past an item's marks, its indent, and the
    // least indent of the rows under it when its line tells it (an item's).
    private data class WalkedRow(
        val line: String,
        val text: String,
        val indent: Int,
        val floor: Int?
    )

    // The lines above, nearest first, each read once and kept, so an indented header can look further up for its item.
    private class LinesAbove(private val lines: Iterator<String>) {
        private val read = mutableListOf<String>()

        fun at(index: Int): String? {
            while (read.size <= index && lines.hasNext()) read += lines.next()
            return read.getOrNull(index = index)
        }

        fun from(index: Int): Sequence<String> = generateSequence(seed = index) {
            it + 1
        }
            .map { at(index = it) }
            .takeWhile { it != null }
            .filterNotNull()
    }
}
