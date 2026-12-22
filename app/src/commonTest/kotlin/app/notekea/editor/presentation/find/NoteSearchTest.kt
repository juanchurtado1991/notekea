package app.notekea.editor.presentation.find

import kotlin.test.Test
import kotlin.test.assertEquals

class NoteSearchTest {
    private val search = NoteSearch()

    @Test
    fun `every match is found, ignoring letter case`() {
        assertEquals(
            listOf(0..5, 19..24),
            search.matches("Arepas with cheese arepas", "AREPAS")
        )
    }

    @Test
    fun `matches never overlap, and an empty query finds nothing`() {
        assertEquals(
            listOf(listOf(0..1, 2..3), emptyList()),
            listOf(
                search.matches("aaaaa", "aa"),
                search.matches("aaaaa", "")
            )
        )
    }

    @Test
    fun `accented and non latin text is found as typed`() {
        assertEquals(
            listOf(10..13),
            search.matches("Leche con café", "CAFÉ")
        )
    }
}
