package app.notekea.chat.domain.answer

import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Held-out 14 and fresh 22, batch 20p: asked how the folders could be laid out, the 12B moved Reading list "to
 * Books", where it is, and said lines twice. The code leaves those lines out, and keeps a note told by its words.
 */
class LayoutLinesTest {
    private val notes = listOf(
        entry(path = "Books/Reading list.md"),
        entry(path = "Templates/Daily.md"),
        entry(path = "Projects/Notekea launch.md"),
        entry(path = "Home.md")
    )

    @Test
    fun `a note sent to the folder it is in, and a line said again, are left out`() {
        val answer = listOf(
            "* Keep: Books",
            "* Move: Reading list to the Books folder.",
            "* Move: Daily to Templates",
            "* Move: Notekea launch to a new Work folder",
            "* Move: Home to a Dashboard folder",
            "* Move: Notekea launch to a new Work folder",
            "- Reading list: a list of books to read."
        ).joinToString(separator = "\n")

        assertEquals(
            expected = listOf(
                "* Keep: Books",
                "* Move: Notekea launch to a new Work folder",
                "* Move: Home to a Dashboard folder",
                "- Reading list: a list of books to read."
            ).joinToString(separator = "\n"),
            actual = LayoutLines.kept(text = answer, notes = notes)
        )
    }
}
