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

    /**
     * Where each cell of [line] is, between its pipes, spaces included; null when it is no row. With
     * [isClosingPipeNeeded] false a row may leave its closing pipe out, as GFM allows (`| Rent | 870`); with
     * [isLinkPipeKept] true a wiki link's pipe stays in its cell (`| [[a|b]] | 2 |`), where the editor draws no row.
     */
    fun cellRanges(
        line: String,
        isClosingPipeNeeded: Boolean = true,
        isLinkPipeKept: Boolean = false
    ): List<IntRange>? {
        val row = line.trimEnd()

        val start = row.indexOfFirst {
            it != ' ' && it != '\t'
        }

        val links = MarkdownPatterns.WIKI_LINK
            .findAll(input = row)
            .map { it.range }
            .toList()

        val allPipes = pipesOf(row = row)

        val linkPipes = allPipes.filter { pipe ->
            links.any {
                pipe in it
            }
        }

        val pipes = allPipes - linkPipes.toSet()

        val isClosed = pipes.size >= MIN_PIPES && pipes.last() == row.lastIndex

        val isRow = pipes.firstOrNull() == start && (isClosed || !isClosingPipeNeeded)

        val isLinkRefused = linkPipes.isNotEmpty() && !isLinkPipeKept
        if (!isRow || isLinkRefused) return null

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
    fun cellsOf(
        line: String,
        isClosingPipeNeeded: Boolean = true,
        isLinkPipeKept: Boolean = false
    ): List<String>? = cellRanges(
        line = line,
        isClosingPipeNeeded = isClosingPipeNeeded,
        isLinkPipeKept = isLinkPipeKept
    )?.map { line.substring(range = it).trim() }

    /** Where [row]'s pipes are, those a cell ends at: every `|` but an escaped one (`\|`). */
    fun pipesOf(row: String): List<Int> = row.indices.filter {
        row[it] == PIPE && row.getOrNull(index = it - 1) != ESCAPE
    }

    /** Whether the line of [text] that starts at [start] opens with a table's pipe, as the editor starts a row. */
    fun opensRow(text: CharSequence, start: Int = 0): Boolean =
        text.getOrNull(index = start) == PIPE

    /**
     * Whether the first of [linesUp], a line and the paragraph's lines above it, nearest first, is a table's row: it
     * and the rows right above it, each opening with a pipe, hold a delimiter row under a header, as GFM starts one.
     * The header may open a list item (`- | a | b |`), its rows indented under it. One pass, a char test per row.
     */
    fun isInTable(linesUp: Sequence<String>): Boolean {
        val rows = mutableListOf<String>()

        for (line in linesUp) {
            if (opensRow(text = line.trimStart())) {
                rows += line
                continue
            }

            val item = LineMarks
                .of(line = line)
                .takeIf { it.isListItem }
                ?.text

            if (item != null && opensRow(text = item)) rows += item
            break
        }

        return rows.dropLast(n = 1).any { row ->
            val isLining = row.all {
                it in DELIMITER_CHARS
            }

            isLining && isDelimiterRow(line = row, isClosingPipeNeeded = false)
        }
    }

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
}
