package app.notekea.feature.editor.domain.editing

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.markdown.TableAlignment
import app.notekea.core.common.markdown.TableRow
import app.notekea.core.notes.domain.text.TextEdit
import app.notekea.feature.editor.domain.blocks.NoteBlocks

class TableEditing {
    fun edit(text: String, cursor: Int, action: TableAction): TextEdit? {
        val blocks = NoteBlocks.of(text)
        val table = TableText.at(text, cursor, blocks) ?: return null

        if (action == TableAction.AFTER) {
            return after(
                text,
                table,
                blocks.end(blocks.at(cursor))
            )
        }

        val cell = table.cellAt(cursor)

        val grid = Grid(
            table.rows.map { row ->
                row.map { text.substring(it.start, it.end).trim() }
            },
            table.alignments,
            cell.row,
            cell.column
        )

        val changed = grid.after(action) ?: return TextEdit(
            table.start,
            table.end,
            "",
            table.start,
            table.start
        )

        val written = changed.written()

        val target = TableText
            .of(written, table.start)
            ?.cell(row = changed.row, column = changed.column) ?: return null

        return TextEdit(
            table.start,
            table.end,
            written,
            target.end,
            target.end
        )
    }

    private fun after(text: String, table: TableText, blockEnd: Int): TextEdit {
        val isReady = text.startsWith(StringPatterns.BLANK_LINE, table.end)

        val cursor = table.end + StringPatterns.BLANK_LINE.length

        return TextEdit(
            if (isReady) cursor else table.end,
            if (isReady) cursor else blockEnd,
            if (isReady) "" else StringPatterns.BLANK_LINE,
            cursor,
            cursor
        )
    }

    private data class Grid(
        val cells: List<List<String>>,
        val alignments: List<TableAlignment>,
        val row: Int,
        val column: Int
    ) {
        fun after(action: TableAction): Grid? = when (action) {
            TableAction.ROW_ABOVE -> {
                withRow(row)
            }

            TableAction.ROW_BELOW -> {
                withRow(row + 1)
            }

            TableAction.NEXT_ROW -> {
                withRow(at = row + 1).copy(column = 0)
            }

            TableAction.COLUMN_LEFT -> {
                withColumn(column)
            }

            TableAction.COLUMN_RIGHT -> {
                withColumn(column + 1)
            }

            TableAction.ALIGN_LEFT -> {
                aligned(TableAlignment.LEFT)
            }

            TableAction.ALIGN_CENTER -> {
                aligned(TableAlignment.CENTER)
            }

            TableAction.ALIGN_RIGHT -> {
                aligned(TableAlignment.RIGHT)
            }

            TableAction.DELETE_ROW -> {
                copy(cells = cells.without(row), row = minOf(row, cells.size - 2)).takeIf { cells.size > 1 }
            }

            TableAction.DELETE_COLUMN -> {
                copy(
                    cells = cells.map { it.without(column) },
                    alignments = alignments.without(column),
                    column = minOf(column, alignments.size - 2)
                ).takeIf { alignments.size > 1 }
            }

            TableAction.AFTER -> {
                this
            }
        }

        fun written(): String {
            val lines = cells.take(n = 1) + listOf(alignments.map { it.mark }) + cells.drop(1)

            return lines.joinToString(StringPatterns.NEW_LINE) { TableRow.written(it) }
        }

        private fun withRow(at: Int): Grid = copy(cells.with(at, List(alignments.size) { "" }), row = at)

        private fun withColumn(at: Int): Grid = copy(
            cells.map { it.with(at, "") },
            alignments.with(at, TableAlignment.NONE),
            column = at
        )

        private fun aligned(alignment: TableAlignment): Grid = copy(
            alignments = alignments.mapIndexed { index, current ->
                when {
                    index != column -> current
                    current == alignment -> TableAlignment.NONE
                    else -> alignment
                }
            }
        )

        private fun <T> List<T>.with(index: Int, item: T): List<T> = toMutableList().apply {
            add(index, item)
        }

        private fun <T> List<T>.without(index: Int): List<T> = filterIndexed { at, _ ->
            at != index
        }
    }
}
