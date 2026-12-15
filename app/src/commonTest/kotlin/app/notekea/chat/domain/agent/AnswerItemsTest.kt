package app.notekea.chat.domain.agent

import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Suite 25, batch 20z: asked for every meeting note, the 12B gave Notekea launch an item, read only as Kickoff links
 * it. An item of a note read that the conclusion tells nothing of is left out.
 */
class AnswerItemsTest {
    private val read = listOf(
        RelativePath("Meetings/2026-10-21 Kickoff.md"),
        RelativePath("Projects/Notekea launch.md"),
        RelativePath("Projects/Budget 2026.md")
    )

    @Test
    fun `an item of a note read that the conclusion tells nothing of is left out`() {
        val answer = listOf(
            "1. **2026-10-21 Kickoff**: the launch is planned for mid-November.",
            "8. **Notekea launch**: an active project.",
            "   - owned by Ana",
            "9. **Budget 2026**: 4500 planned for the kitchen."
        ).joinToString(separator = "\n")

        val conclusion =
            "Kickoff (2026-10-21): the launch, tracked in [[Notekea launch]]. Budget plans 4500."

        assertEquals(
            expected = listOf(
                "1. **2026-10-21 Kickoff**: the launch is planned for mid-November.",
                "9. **Budget 2026**: 4500 planned for the kitchen."
            ).joinToString(separator = "\n"),
            actual = AnswerItems.kept(answer = answer, conclusion = conclusion, read = read)
        )
    }
}
