package app.notekea.editor.presentation.view

import app.notekea.editor.domain.NoteBlocks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BlockItemsTest {
    private val text = "one\n\ntwo\n\nthree\n\nfour\n\nfive"
    private val blocks = NoteBlocks.of(text)

    @Test
    fun `the blocks of the window share one item`() {
        val items = BlockItems(
            blocks,
            1..3
        )

        assertEquals(3, items.count)

        assertTrue(items.isWindow(1))

        assertEquals(
            listOf(0, 1, 4),
            (0 until 3).map { items.blockOf(it) }
        )

        assertEquals(
            listOf(0, 1, 1, 1, 2),
            (0 until 5).map { items.itemOf(it) }
        )
    }

    @Test
    fun `the window shows its blocks without the line break ending the last blank line`() {
        val items = BlockItems(
            blocks,
            1..2
        )

        assertEquals(
            "two\n\nthree\n",
            text.substring(items.shown.min, items.shown.max)
        )
    }

    @Test
    fun `a block's text leaves out the line break ending its blank line, but the last block has none`() {
        val items = BlockItems(
            blocks,
            0..0
        )

        assertEquals(
            "one\n",
            items.textOf(text, 0)
        )

        assertEquals(
            "five",
            items.textOf(text, 4)
        )
    }
}
