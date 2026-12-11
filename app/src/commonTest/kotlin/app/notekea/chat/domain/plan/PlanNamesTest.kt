package app.notekea.chat.domain.plan

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The code review of 2026-12-11: a folder named by a last name two folders share was the first of them in the notes'
 * order, and a note written as a link with its ".md" or a shown text ("[[Retro|the retro]]") was no note.
 */
class PlanNamesTest {
    private val check = CheckPlanUseCase()

    private val notes = listOf(
        entry(path = "Retro.md"),
        entry(path = "Work/Archive/Q1.md"),
        entry(path = "Personal/Archive/Trips.md")
    )

    private fun checked(step: PlannedStep): Outcome<List<ActionStep>, ActionProblem> = check(
        steps = listOf(step),
        notes = notes,
        openNote = null
    )

    private fun moved(target: String) = PlannedStep(
        kind = ActionKind.MOVE,
        fields = mapOf(ActionField.TARGET to target),
        notes = listOf("Retro")
    )

    @Test
    fun `a folder name two folders share is asked by its path, never the first of them`() {
        val shared = listOf("Personal/Archive", "Work/Archive").map { RelativePath(value = it) }

        assertEquals(
            expected = listOf<Any?>(
                Outcome.Failure(
                    error = ActionProblem.UnknownFolder(name = "Archive", shared = shared)
                ),
                RelativePath(value = "Work/Archive")
            ),
            actual = listOf(
                checked(step = moved(target = "Archive")),
                (checked(step = moved(target = "Work/Archive")) as Outcome.Success)
                    .value
                    .single()
                    .target
            )
        )
    }

    @Test
    fun `a note written as a link is found with its extension or its shown text`() {
        val linked = listOf("[[Retro.md]]", "[[Retro|the retro]]").map { name ->
            val step = PlannedStep(
                kind = ActionKind.ADD_TAG,
                fields = mapOf(ActionField.TAG to "done"),
                notes = listOf(name)
            )

            (checked(step = step) as Outcome.Success).value.single().notes
        }

        val retro = listOf(RelativePath(value = "Retro.md"))

        assertEquals(
            expected = listOf(retro, retro),
            actual = linked
        )
    }
}
