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
        val toAna = taskOn(ANA)
        val toLaunch = taskOn(LAUNCH)

        val both = AgentStep.Proposed(
            listOf(toAna, toLaunch),
            ""
        )

        val again = both.copy(listOf(toAna))

        assertEquals(
            listOf(listOf(toLaunch), listOf(toAna)),
            listOf(stepsOf(both, toAna), stepsOf(again, toAna))
        )
    }

    @Test
    fun `a step that asks for another value is not the one already made`() {
        val food = ActionStep(ActionKind.ADD_TAG, listOf(ANA), tag = "food")
        val dinner = food.copy(tag = "dinner")
        val toLaunch = taskOn(LAUNCH)

        assertEquals(
            listOf(dinner, toLaunch),
            stepsOf(AgentStep.Proposed(listOf(food, dinner, toLaunch), ""), food)
        )
    }

    @Test
    fun `a note written again is the same step whatever its text was and is`() {
        val rewrite = ActionStep(ActionKind.REWRITE_NOTE, listOf(ANA), text = "Tidy it", line = "before")
        val toLaunch = taskOn(LAUNCH)

        assertEquals(
            listOf(toLaunch),
            stepsOf(AgentStep.Proposed(listOf(rewrite.copy(line = "after"), toLaunch), ""), rewrite)
        )
    }

    private fun stepsOf(step: AgentStep, done: ActionStep): List<ActionStep> {
        val left = DoneAgain.of(step, listOf(done))
        return (left as AgentStep.Proposed).steps
    }

    private fun taskOn(note: RelativePath) = ActionStep(
        ActionKind.ADD_TASK,
        listOf(note),
        text = "Ask Ana about the demo video"
    )

    private companion object {
        val ANA = RelativePath("Meetings/1-1 Ana.md")
        val LAUNCH = RelativePath("Projects/Notekea launch.md")
    }
}
