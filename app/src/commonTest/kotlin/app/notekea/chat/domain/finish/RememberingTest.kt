package app.notekea.chat.domain.finish

import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** The memory's line for the option the person chose: the note it names, never another of the same name. */
class RememberingTest {
    private val remembering = Remembering(
        "the budget",
        listOf(
            RelativePath("Work/Budget 2026.md"),
            RelativePath("Home/Budget 2026.md")
        )
    )

    // The code review of 2026-12-01: an option that wrote more than the path remembered the first note of its name.
    @Test
    fun `an option that names one of two notes of a name by its folder remembers that one, a bare name none`() {
        assertEquals(
            listOf("\"the budget\" is [[Home/Budget 2026]]", null),
            listOf(
                remembering.lineFor("Home/Budget 2026 (the household one)"),
                remembering.lineFor("Budget 2026, the one I use")
            )
        )
    }

    @Test
    fun `an option names a note however either writes its accents`() {
        val jose = Remembering("Jos\u00E9", listOf(RelativePath("People/Jose\u0301.md"), RelativePath("People/Ana.md")))

        assertEquals(
            "\"Jos\u00E9\" is [[Jose\u0301]]",
            jose.lineFor("Jos\u00E9, my brother")
        )
    }
}
