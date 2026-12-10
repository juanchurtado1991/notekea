package app.notekea.chat.domain.plan

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The developer's use of 2026-12-10: "conecta el gráfico con la nota de Qwen" found no chart, as the chat knew only
 * the vault's notes. A link may lead to one of the vault's charts, by its name.
 */
class ChartLinkTargetTest {
    @Test
    fun `a link leads to the vault's chart of the name`() {
        val chart = RelativePath(value = "Ecosistema Qwen.canvas")

        val checked = CheckPlanUseCase()(
            steps = listOf(
                PlannedStep(
                    kind = ActionKind.LINK_NOTES,
                    fields = mapOf(ActionField.NOTE to "Qwen 4", ActionField.TARGET to "Ecosistema Qwen")
                )
            ),
            notes = listOf(entry(path = "Qwen 4.md")),
            openNote = null,
            charts = listOf(chart)
        )

        val target = (checked as? Outcome.Success)?.value?.single()?.target
        assertEquals(expected = chart, actual = target)
    }

    // The developer's vault, 2026-12-10: the chart named as the note that gets the link, its name cut short.
    @Test
    fun `a chart named as the note that gets the link, its name cut short, is put in the note`() {
        val chart = RelativePath(value = "Ecosistema Qwen y Study Cards.canvas")

        val checked = CheckPlanUseCase()(
            steps = listOf(
                PlannedStep(
                    kind = ActionKind.LINK_NOTES,
                    fields = mapOf(ActionField.NOTE to "Ecosistema Qwen", ActionField.TARGET to "Qwen 4")
                )
            ),
            notes = listOf(entry(path = "Qwen 4.md")),
            openNote = null,
            charts = listOf(chart)
        )

        val step = (checked as? Outcome.Success)?.value?.single()

        assertEquals(
            expected = listOf(RelativePath(value = "Qwen 4.md")) to chart,
            actual = step?.notes to step?.target
        )
    }
}
