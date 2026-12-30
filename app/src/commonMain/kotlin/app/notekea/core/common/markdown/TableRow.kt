package app.notekea.core.common.markdown

object TableRow {
    private const val ESCAPE = '\\'
    private const val PIPE = '|'
    private const val MIN_PIPES = 2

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

    fun isDelimiterRow(line: String, isClosingPipeNeeded: Boolean = true): Boolean = cellsOf(
        line = line,
        isClosingPipeNeeded = isClosingPipeNeeded
    )?.all {
        TableAlignment.of(delimiterCell = it) != null
    } == true

    fun written(cells: List<String>): String = cells.joinToString(
        MarkdownSyntax.TABLE_CELL_SEPARATOR,
        MarkdownSyntax.TABLE_ROW_START,
        MarkdownSyntax.TABLE_ROW_END
    )

    fun cellsOf(
        line: String,
        isClosingPipeNeeded: Boolean = true,
        linkPipe: LinkPipe = LinkPipe.NO_ROW
    ): List<String>? = cellRanges(
        line,
        isClosingPipeNeeded,
        linkPipe
    )?.map { line.substring(it).trim() }

    fun rowOf(line: String): String? = line
        .substring(startIndex = LineMarks.of(line).itemTextStart)
        .takeIf { opensRow(it) }

    fun pipesOf(row: String): List<Int> = row.indices.filter {
        row[it] == PIPE && row.getOrNull(index = it - 1) != ESCAPE
    }

    fun opensRow(text: CharSequence, start: Int = 0): Boolean = text.getOrNull(index = start) == PIPE

    fun isCut(line: String): Boolean {
        val row = line.trim()
        return row.startsWith(PIPE) && !row.endsWith(PIPE)
    }

    fun withoutEdges(line: String): String = line.trim(PIPE, ' ')

    fun cellsJoined(line: String, separator: String): String = CELL_EDGE.replace(withoutEdges(line), separator)

    private val CELL_EDGE = Regex("\\s*\\|\\s*")
}
