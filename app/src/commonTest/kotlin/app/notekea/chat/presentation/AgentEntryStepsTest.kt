package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatGoal
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.chat.presentation.viewmodel.after
import kotlin.test.Test
import kotlin.test.assertEquals

/** How the entry of a turn of the loop ends: whether its answer is shown or the not found reply. */
class AgentEntryStepsTest {
    private val asked = ChatEntry(
        id = 1,
        question = "How much did the garden cost?",
        scope = ChatScope.VAULT,
        step = ChatStep.WRITING,
        answer = "",
        sources = emptyList(),
        scopeName = null,
        outcome = null,
        error = null
    )

    private fun endedOn(summary: String): List<Any?> {
        val entry = asked.after(step = AgentStep.Finished(summary = summary))
        return listOf(entry.outcome, entry.answer)
    }

    // The code review of 2026-12-01: the answer asks to say what the notes lack beside what they hold, and that
    // wording was read as not found, so the part the notes answer was blanked.
    @Test
    fun `an answer that says what the notes lack beside what they hold is shown`() {
        val partial = "The notes do not give the price, but Garden budget lists $120."

        assertEquals(
            expected = listOf(TurnOutcome.ANSWERED, partial),
            actual = endedOn(summary = partial)
        )
    }

    @Test
    fun `no answer, or the not found reply, ends on not found`() {
        assertEquals(
            expected = listOf(TurnOutcome.NOT_FOUND, "", TurnOutcome.NOT_FOUND, ""),
            actual = endedOn(summary = " ") + endedOn(summary = AnswerPrompt.NOT_FOUND)
        )
    }

    // The developer, 2026-12-07: the folded steps are titled with what the turn sets out to do, told by the code.
    @Test
    fun `a routed turn takes its goal from its work and its skill`() {
        val goals = listOf(
            AgentStep.Routed(kind = WorkKind.WRITE, skill = "study cards"),
            AgentStep.Routed(kind = WorkKind.WRITE, skill = null),
            AgentStep.Routed(kind = WorkKind.ASK, skill = null)
        ).map { asked.after(step = it).goal }

        assertEquals(
            expected = listOf(ChatGoal.CARDS, ChatGoal.WRITE, ChatGoal.LOOK),
            actual = goals
        )
    }
}
