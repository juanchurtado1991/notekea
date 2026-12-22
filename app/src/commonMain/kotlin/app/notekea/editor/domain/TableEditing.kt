package app.notekea.editor.domain

import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.markdown.TableAlignment
import app.notekea.core.notes.domain.TextEdit

/**
 * A table edited from the cell the cursor is in, one [TextEdit] per [TableAction]; null where the cursor is not in a
 * table that can be edited by cells ([TableText]). A change to its rows or columns writes the whole table again, with
 * one space around each cell; deleting its only row or column deletes it.
 */
class TableEditing {
    fun edit(text: String, cursor: Int, action: TableAction): TextEdit? {
        val blocks = NoteBlocks.of(text)
        val block = blocks.at(cursor.coerceIn(0..text.length))
        val start = blocks.start(block)

        val table = TableText.of(
            text.substring(
                start,
                blocks.textEnd(block..block)
            ),
            start
        ) ?: return null

        if (action == TableAction.AFTER) {
            return after(
                text,
                table,
                blocks.end(block)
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

    /** One blank line under the [table], whatever was there until [blockEnd], and the cursor after it. */
    private fun after(text: String, table: TableText, blockEnd: Int): TextEdit {
        val isReady = text.startsWith(BLANK_LINE, table.end)

        val cursor = table.end + BLANK_LINE.length

        return TextEdit(
            if (isReady) cursor else table.end,
            if (isReady) cursor else blockEnd,
            if (isReady) "" else BLANK_LINE,
            cursor,
            cursor
        )
    }

    /** A table's texts, [cells] with the header first, and the cell ([row], [column]) the cursor is in. */
    private data class Grid(
        val cells: List<List<String>>,
        val alignments: List<TableAlignment>,
        val row: Int,
        val column: Int
    ) {
        /** The table after [action], with the cursor's new cell; null when nothing is left of it. */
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
                copy(
                    cells = cells.without(row),
                    row = minOf(row, cells.size - 2)
                ).takeIf { cells.size > 1 }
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

            return lines.joinToString("\n") {
                it.joinToString(
                    MarkdownSyntax.TABLE_CELL_SEPARATOR,
                    MarkdownSyntax.TABLE_ROW_START,
                    MarkdownSyntax.TABLE_ROW_END
                )
            }
        }

        private fun withRow(at: Int): Grid = copy(
            cells.with(
                at,
                List(alignments.size) { "" }
            ),
            row = at
        )

        private fun withColumn(at: Int): Grid = copy(
            cells.map { it.with(at, "") },
            alignments.with(at, TableAlignment.NONE),
            column = at
        )

        /** The cursor's column lined up as [alignment] says; as it already is, it goes back to no alignment. */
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

    companion object {
        private const val BLANK_LINE = "\n\n"
    }
}
