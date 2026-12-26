package app.notekea.chat.domain.finish

import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** The memory's line for the note the person chose, never another of the same name. */
class RememberingTest {
    @Test
    fun `the note chosen is remembered by its name, or by its path when another offered shares it`() {
        val home = RelativePath("Home/Budget 2026.md")
        val castro = RelativePath("People/Laura Castro.md")

        assertEquals(
            listOf("\"the budget\" is [[Home/Budget 2026]]", "\"Laura\" is [[Laura Castro]]"),
            listOf(
                Remembering("the budget", listOf(RelativePath("Work/Budget 2026.md"), home)).lineFor(home),
                Remembering("Laura", listOf(castro, RelativePath("People/Laura Méndez.md"))).lineFor(castro)
            )
        )
    }
}
