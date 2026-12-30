package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.CheckPlanUseCase
import app.notekea.feature.chat.domain.actions.PlannedStep
import kotlin.test.Test
import kotlin.test.assertEquals

class ChartLinkTargetTest {
    @Test
    fun `a link leads to the vault's chart of the name`() {
        val chart = RelativePath("Ecosistema Qwen.canvas")

        val checked = CheckPlanUseCase()(
            listOf(
                PlannedStep(
                    ActionKind.LINK_NOTES,
                    mapOf(ActionField.NOTE to "Qwen 4", ActionField.TARGET to "Ecosistema Qwen")
                )
            ),
            listOf(entry("Qwen 4.md")),
            null,
            charts = listOf(chart)
        )

        val target = (checked as? Outcome.Success)?.value?.single()?.target
        assertEquals(chart, target)
    }

    @Test
    fun `a chart named as the note that gets the link, its name cut short, is put in the note`() {
        val chart = RelativePath("Ecosistema Qwen y Study Cards.canvas")

        val checked = CheckPlanUseCase()(
            listOf(
                PlannedStep(
                    ActionKind.LINK_NOTES,
                    mapOf(ActionField.NOTE to "Ecosistema Qwen", ActionField.TARGET to "Qwen 4")
                )
            ),
            listOf(entry("Qwen 4.md")),
            null,
            charts = listOf(chart)
        )

        val step = (checked as? Outcome.Success)?.value?.single()

        assertEquals(listOf(RelativePath("Qwen 4.md")) to chart, step?.notes to step?.target)
    }

    @Test
    fun `a part of one chart's name leads to that chart, and a note of the name to the note`() {
        val chart = RelativePath("Ecosistema Qwen y Study Cards.canvas")

        val targets = listOf("Study Cards", "Qwen").map { target ->
            val checked = CheckPlanUseCase()(
                listOf(
                    PlannedStep(
                        ActionKind.LINK_NOTES,
                        mapOf(ActionField.NOTE to "Qwen 4", ActionField.TARGET to target)
                    )
                ),
                listOf(entry("Qwen 4.md"), entry("Qwen.md")),
                null,
                charts = listOf(chart)
            )

            (checked as? Outcome.Success)?.value?.single()?.target
        }

        assertEquals(listOf(chart, RelativePath("Qwen.md")), targets)
    }

    @Test
    fun `a name two charts share leads to none, and its path to the one it names`() {
        val charts = listOf("Home/Plan.canvas", "Work/Plan.canvas").map { RelativePath(it) }

        val (shared, whole) = listOf("Plan", "Work/Plan").map { target ->
            CheckPlanUseCase()(
                listOf(
                    PlannedStep(
                        ActionKind.LINK_NOTES,
                        mapOf(ActionField.NOTE to "Qwen 4", ActionField.TARGET to target)
                    )
                ),
                listOf(entry("Qwen 4.md")),
                null,
                charts = charts
            )
        }

        assertEquals(
            listOf(ActionProblem.SharedName("Plan", charts.map { it.value }), charts.last()),
            listOf((shared as? Outcome.Failure)?.error, (whole as? Outcome.Success)?.value?.single()?.target)
        )
    }
}
