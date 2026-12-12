package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.plan.ReadPage
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatGoal
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.chat.presentation.viewmodel.after
import app.notekea.core.notes.domain.RelativePath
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
    fun `a routed turn takes its goal from its work and its skill's tools`() {
        val goals = listOf(
            AgentStep.Routed(kind = WorkKind.WRITE, tools = setOf("make_cards")),
            AgentStep.Routed(kind = WorkKind.WRITE),
            AgentStep.Routed(kind = WorkKind.ASK)
        ).map { asked.after(step = it).goal }

        assertEquals(
            expected = listOf(ChatGoal.CARDS, ChatGoal.WRITE, ChatGoal.LOOK),
            actual = goals
        )
    }

    // The developer, 2026-12-10 (reversing 2026-12-07): an answer that says what the notes lack offers the web, one
    // they answer whole does not (held-out web 1 and 2); one from pages lists them apart, and offers nothing more.
    @Test
    fun `an answer saying what the notes lack offers the web, a whole one or one from pages does not`() {
        val note = AnswerSource(
            number = 1,
            note = RelativePath(value = "Ghost.md"),
            headingPath = emptyList(),
            range = IntRange.EMPTY,
            text = ""
        )

        val page = ReadPage(address = "https://ghost.dev", text = "Ghost")

        val fromNotes = asked.after(
            step = AgentStep.Finished(summary = "A serializer.", sources = listOf(note))
        )

        val lacking = listOf(
            "The notes do not contain how many days San Marzano tomatoes take.",
            "Ghost is a serializer [1]. The notes do not say who wrote it.",
            "Las notas no indican el precio del tren."
        ).map { asked.after(step = AgentStep.Finished(summary = it)) }

        val fromPages = asked.after(
            step = AgentStep.Finished(
                summary = "A serializer.",
                sources = listOf(note),
                pages = listOf(page)
            )
        )

        assertEquals(
            expected = listOf(
                false to emptyList(),
                false to listOf(page),
                true to emptyList(),
                true to emptyList(),
                true to emptyList()
            ),
            actual = (listOf(fromNotes, fromPages) + lacking).map {
                it.canSearchWeb to it.pages
            }
        )
    }

    // Holdout web 6 (2026-12-12): a private person's details get no web offer, found in part or not at all.
    @Test
    fun `an answer about a private person offers no web, found or not`() {
        val note = AnswerSource(
            number = 1,
            note = RelativePath(value = "Garden plan.md"),
            headingPath = emptyList(),
            range = IntRange.EMPTY,
            text = ""
        )

        val offered = listOf(
            AgentStep.Finished(
                summary = "Marta helped with the beds.",
                sources = listOf(note),
                isPrivate = true
            ),
            AgentStep.Finished(summary = AnswerPrompt.NOT_FOUND, isPrivate = true),
            AgentStep.Finished(
                summary = "The notes do not give Marta's number.",
                sources = listOf(note)
            )
        ).map { asked.after(step = it).canSearchWeb }

        assertEquals(
            expected = listOf(false, false, true),
            actual = offered
        )
    }
}
