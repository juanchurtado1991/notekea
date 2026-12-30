package app.notekea.feature.chat.domain.finish

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.PlannedStep
import kotlin.test.Test
import kotlin.test.assertEquals

class GroundedStepsTest {
    private val page = "https://example.org/figs"
    private val other = "https://example.org/plums"

    private fun sourcesOf(vararg steps: PlannedStep): List<String> = GroundedSteps
        .of(AgentProposal(steps.toList()), listOf(RelativePath("Garden/Figs.md")), listOf(page))
        .steps
        .first()
        .notes

    private fun written(vararg notes: String) = PlannedStep(ActionKind.WRITE_FROM_NOTES, notes = notes.toList())

    @Test
    fun `a note is written from the task's pages too, unless a step names one or keeps it whole`() {
        val clip = PlannedStep(ActionKind.CLIP_URL, mapOf(ActionField.URL to page))

        assertEquals(
            listOf(
                listOf("Garden/Figs", page),
                listOf("Trees", page),
                listOf(other),
                listOf("Trees"),
                listOf("Trees")
            ),
            listOf(
                sourcesOf(written()),
                sourcesOf(written("Trees")),
                sourcesOf(written(other)),
                sourcesOf(written("Trees"), clip),
                sourcesOf(written("Trees"), written(page))
            )
        )
    }
}
