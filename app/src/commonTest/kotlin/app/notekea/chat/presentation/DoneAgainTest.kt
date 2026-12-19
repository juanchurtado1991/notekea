package app.notekea.chat.presentation

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.presentation.viewmodel.DoneAgain
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** A card that goes on with a request already done holds none of the steps the person already made. */
class DoneAgainTest {
    // Fresh 8, batch 20c: "ponlo también en la nota del launch" added the task to 1-1 Ana a second time.
    @Test
    fun `a step already made is left out of the card that goes on with it`() {
        val toAna = taskOn(note = ANA)
        val toLaunch = taskOn(note = LAUNCH)

        val both = AgentStep.Proposed(
            steps = listOf(toAna, toLaunch),
            summary = ""
        )

        val again = both.copy(steps = listOf(toAna))

        assertEquals(
            expected = listOf(listOf(toLaunch), listOf(toAna)),
            actual = listOf(stepsOf(step = both, done = toAna), stepsOf(step = again, done = toAna))
        )
    }

    private fun stepsOf(step: AgentStep, done: ActionStep): List<ActionStep> {
        val left = DoneAgain.of(step = step, done = listOf(done))
        return (left as AgentStep.Proposed).steps
    }

    private fun taskOn(note: RelativePath) = ActionStep(
        kind = ActionKind.ADD_TASK,
        notes = listOf(note),
        text = "Ask Ana about the demo video"
    )

    private companion object {
        val ANA = RelativePath(value = "Meetings/1-1 Ana.md")
        val LAUNCH = RelativePath(value = "Projects/Notekea launch.md")
    }
}
