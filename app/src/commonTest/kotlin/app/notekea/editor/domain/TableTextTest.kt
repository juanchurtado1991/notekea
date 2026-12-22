package app.notekea.editor.domain

import app.notekea.core.domain.markdown.TableAlignment
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class TableTextTest {
    @Test
    fun `a table's cells are its texts without the spaces around them, the header first`() {
        val text = "| Name | Qty |\n| :-- | --: |\n| Corn flour |2|\n|  | \\| |\n"

        val table = assertNotNull(
            TableText.of(text, OFFSET)
        )

        assertEquals(
            listOf(listOf("Name", "Qty"), listOf("Corn flour", "2"), listOf("", "\\|")),
            table.rows.map { row ->
                row.map {
                    text.substring(
                        it.start - OFFSET,
                        it.end - OFFSET
                    )
                }
            }
        )

        assertEquals(
            listOf(TableAlignment.LEFT, TableAlignment.RIGHT),
            table.alignments
        )

        assertEquals(
            OFFSET to OFFSET + text.length - 1,
            table.start to table.end
        )
    }

    // The code review of 2026-11-22: a row after a Windows line break had its cells one character early.
    @Test
    fun `the cells of a table with Windows line breaks are where its texts are`() {
        val text = "| Name | Qty |\r\n| :-- | --: |\r\n| Corn flour | 2 |\r\n| Salt | 1 |\r\n"

        val table = assertNotNull(
            TableText.of(text, OFFSET)
        )

        assertEquals(
            listOf(listOf("Name", "Qty"), listOf("Corn flour", "2"), listOf("Salt", "1")),
            table.rows.map { row ->
                row.map {
                    text.substring(
                        it.start - OFFSET,
                        it.end - OFFSET
                    )
                }
            }
        )
    }

    @Test
    fun `an empty cell keeps the cursor between its two spaces, and a cell keeps one typed space at its end`() {
        val table = assertNotNull(TableText.of("|  | a  |\n| --- | --- |"))

        assertEquals(
            listOf(2 to 2, 5 to 7),
            table.rows[0].map {
                it.start to it.end
            }
        )
    }

    @Test
    fun `text that is not just a table of whole rows is not edited by cells`() {
        assertEquals(
            List(NOT_TABLES.size) { null },
            NOT_TABLES.map { TableText.of(it) }
        )
    }

    @Test
    fun `an offset outside the cells belongs to the nearest one`() {
        val text = "| a | b |\n| --- | --- |\n| c | d |\n\n"
        val table = assertNotNull(TableText.of(text))

        assertEquals(
            listOf(0 to 0, 0 to 0, 0 to 1, 0 to 1, 1 to 0, 1 to 1),
            listOf(0, 2, 5, 12, 25, text.length).map {
                val cell = table.cellAt(it)
                cell.row to cell.column
            }
        )
    }

    @Test
    fun `text can be written under a table only after a blank line`() {
        assertNull(TableText.of("| a |\n| --- |\n")?.afterStart)
        assertNull(TableText.of("| a |\n| --- |")?.afterStart)

        assertEquals(
            OFFSET + 15,
            TableText.of("| a |\n| --- |\n\n", OFFSET)?.afterStart
        )
    }

    companion object {
        private const val OFFSET = 40

        private val NOT_TABLES = listOf(
            "Plain text",
            "| a | b |",
            "| a | b |\n| --- |",
            "| a | b |\n| --- | --- |\n| c |",
            "| a | b |\n| --- | --- |\n| c | d | e |",
            "a | b\n--- | ---",
            " | a |\n | --- |",
            "| a |\n| --- |\nText under it",
            "| a |\n| -x- |",
            "| [[Note|alias]] |\n| --- |",
            "| ![[image.png]] |\n| --- |"
        )
    }
}
