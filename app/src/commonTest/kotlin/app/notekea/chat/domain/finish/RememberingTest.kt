package app.notekea.chat.domain.finish

import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** The memory's line for the option the person chose: the note it names, never another of the same name. */
class RememberingTest {
    private val remembering = Remembering(
        said = "the budget",
        notes = listOf(
            RelativePath(value = "Work/Budget 2026.md"),
            RelativePath(value = "Home/Budget 2026.md")
        )
    )

    // The code review of 2026-12-01: an option that wrote more than the path remembered the first note of its name.
    @Test
    fun `an option that names one of two notes of a name by its folder remembers that one, a bare name none`() {
        assertEquals(
            expected = listOf("\"the budget\" is [[Home/Budget 2026]]", null),
            actual = listOf(
                remembering.lineFor(option = "Home/Budget 2026 (the household one)"),
                remembering.lineFor(option = "Budget 2026, the one I use")
            )
        )
    }
}
