package app.notekea.editor.domain

import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.markdown.MarkdownBlocks
import app.notekea.core.domain.markdown.TableAlignment
import app.notekea.core.domain.markdown.TableRow

/**
 * A block that is one table and nothing else, so it can be edited by cells: [rows] has the header first (the delimiter
 * row only gives the [alignments]). [afterStart] is where text can be written under it, if the block has a second blank
 * line.
 */
class TableText private constructor(
    val start: Int,
    val end: Int,
    val alignments: List<TableAlignment>,
    val rows: List<List<TableCell>>,
    val afterStart: Int?
) {
    fun cell(row: Int, column: Int): TableCell? = rows
        .getOrNull(row)
        ?.getOrNull(index = column)

    /** The cell [offset] is in; for an offset in a pipe, the delimiter row or under the table, the nearest one. */
    fun cellAt(offset: Int): TableCell = rows
        .flatten()
        .minBy { maxOf(it.start - offset, offset - it.end, 0) }

    companion object {
        private const val PADDING = ' '

        /** The table [cursor]'s block of [text] is; null when it is anything else, code with a pipe included. */
        fun at(
            text: String,
            cursor: Int,
            blocks: NoteBlocks = NoteBlocks.of(text)
        ): TableText? {
            val block = blocks.at(cursor)
            val start = blocks.start(block)
            return of(text.substring(start, blocks.textEnd(block..block)), start)
        }

        /**
         * The table that [text], a block [offset] into the note, is; null unless every line is a row between pipes with
         * the header's cell count. An alias pipe in a link (`[[a|b]]`) does not split a cell.
         */
        fun of(text: CharSequence, offset: Int = 0): TableText? {
            if (!TableRow.opensRow(text)) return null

            val content = text.trimEnd()
            // Cut at new lines only: cut at `\r` too, a row after `\r\n` would start one early.
            val lines = content.split(NEW_LINE_CHAR)

            val isNoTable = lines.size < 2 || MarkdownBlocks.mayHoldWikiEmbed(content)
            if (isNoTable) return null

            var lineStart = 0

            val raw = lines.map { line ->
                rawCells(
                    line = line,
                    lineStart = lineStart
                ).also { lineStart += line.length + 1 } ?: return null
            }

            val alignments = raw[1].map {
                TableAlignment.of(text.substring(it)) ?: return null
            }

            if (raw.any { it.size != raw[0].size }) return null

            val rows = (raw.take(n = 1) + raw.drop(2)).mapIndexed { row, cells ->
                cells.mapIndexed { column, range ->
                    cellOf(text = text, raw = range, offset = offset).copy(
                        row,
                        column
                    )
                }
            }

            val after = content.length + 2

            return TableText(
                offset,
                offset + content.length,
                alignments,
                rows,
                (offset + after).takeIf {
                    text.length >= after && text.endsWithBlank(after)
                }
            )
        }

        private fun CharSequence.endsWithBlank(end: Int): Boolean =
            this[end - 1] == NEW_LINE_CHAR && this[end - 2] == NEW_LINE_CHAR

        /** What is between the pipes of [line], which starts [lineStart] into the text; null if it is not a row. */
        private fun rawCells(line: String, lineStart: Int): List<IntRange>? = TableRow
            .cellRanges(line)
            ?.map {
                (lineStart + it.first)..(lineStart + it.last)
            }

        /** The cell of the [raw] text between two pipes, trimmed of the spaces around it. */
        private fun cellOf(text: CharSequence, raw: IntRange, offset: Int): TableCell {
            val rawEnd = raw.last + 1
            val hasPadding = rawEnd > raw.first && text[rawEnd - 1] == PADDING
            val end = if (hasPadding) rawEnd - 1 else rawEnd

            val start = raw.firstOrNull {
                !text[it].isWhitespace()
            } ?: minOf(raw.first + 1, rawEnd)

            return TableCell(
                0,
                0,
                offset + start,
                offset + maxOf(start, end)
            )
        }
    }
}
