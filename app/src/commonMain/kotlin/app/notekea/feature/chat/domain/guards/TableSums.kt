package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.figures.Figure
import app.notekea.core.common.figures.FigureReader
import app.notekea.core.common.figures.FigureValues
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.TableRow
import app.notekea.feature.chat.domain.tools.app.FigureSum
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.domain.turn.Found

internal object TableSums {
    fun of(text: String, note: String, found: List<Found>): String? {
        val row = text.lines().firstNotNullOfOrNull { TableRow.cellsOf(it) } ?: return null
        val name = RelativePath(note).nameWithoutExtension

        val (header, all) = found
            .asReversed()
            .filter { it.isOf(ReadTool.NAME) && name in it.result.notes }
            .firstNotNullOfOrNull { tableIn(it.own, row.size) }
            ?: return null

        val columns = header
            .indices
            .associateWith { column -> all.mapNotNull { row -> row[column] } }
            .filterValues { it.size == all.size && FigureSum.unitsOf(it).size < 2 }

        if (columns.isEmpty()) return null

        val isTotal = all.size > 1 && columns.values.all { figures ->
            FigureValues.isSame(figures.dropLast(1).sumOf { it.value }, figures.last().value)
        }

        val added = if (isTotal) columns.mapValues { (_, figures) -> figures.dropLast(1) } else columns

        return added.entries.joinToString("; ", "$PREFIX: ") { (column, figures) ->
            "${header[column]} ${FigureSum.of(figures)}"
        }
    }

    private fun tableIn(text: String, width: Int): Pair<List<String>, List<List<Figure?>>>? {
        val tables = mutableListOf<List<List<String>>>()
        var current = mutableListOf<List<String>>()

        text.lines().forEach { line ->
            val cells = TableRow.cellsOf(line)

            if (cells == null) {
                if (current.isNotEmpty()) tables += current
                current = mutableListOf()
            } else if (!TableRow.isDelimiterRow(line)) {
                current += cells
            }
        }

        if (current.isNotEmpty()) tables += current

        val table = tables.lastOrNull { rows ->
            rows.size >= 2 && rows.all { it.size == width }
        } ?: return null

        val reader = FigureReader(text)
        return table.first() to table.drop(1).map { row -> row.map { reader.wholeOf(it) } }
    }

    private const val PREFIX = "sums of the columns of the table read"
}
