package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.domain.writing.ReadPage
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

    // The developer, 2026-12-10 (reversing 2026-12-07): the turn's end decides the web offer ([LoopEndTest]); the
    // entry shows it, and lists the pages an answer read apart from the notes.
    @Test
    fun `an answer shows the web offer its turn decided, and keeps its pages apart`() {
        val note = AnswerSource(
            number = 1,
            note = RelativePath(value = "Ghost.md"),
            headingPath = emptyList(),
            range = IntRange.EMPTY,
            text = ""
        )

        val page = ReadPage(address = "https://ghost.dev", text = "Ghost")

        val entries = listOf(
            AgentStep.Finished(summary = "A serializer.", sources = listOf(note)),
            AgentStep.Finished(summary = "The notes do not say who wrote it.", isWebOffered = true),
            AgentStep.Finished(
                summary = "A serializer.",
                sources = listOf(note),
                pages = listOf(page)
            )
        ).map { asked.after(step = it) }

        assertEquals(
            expected = listOf(false to emptyList(), true to emptyList(), false to listOf(page)),
            actual = entries.map {
                it.canSearchWeb to it.pages
            }
        )
    }

    // Holdout web 6 (2026-12-12): a private person's details the notes lack get no web offer; an answer's offer is
    // decided where the turn ends ([LoopEndTest]).
    @Test
    fun `the not found reply shows the web offer its turn decided`() {
        val offered = listOf(
            AgentStep.Finished(summary = AnswerPrompt.NOT_FOUND),
            AgentStep.Finished(summary = AnswerPrompt.NOT_FOUND, isWebOffered = true)
        ).map { asked.after(step = it).canSearchWeb }

        assertEquals(
            expected = listOf(false, true),
            actual = offered
        )
    }

    // Holdout web 6 (2026-12-12): the turn's word that a private person was not searched reaches the chat, under the
    // not found reply and under an answer from the notes.
    @Test
    fun `a turn whose web was a private person's carries that to the chat`() {
        val withheld = listOf(
            AgentStep.Finished(summary = AnswerPrompt.NOT_FOUND, isPersonWithheld = true),
            AgentStep.Finished(summary = "A serializer.", isPersonWithheld = true),
            AgentStep.Finished(summary = "A serializer.")
        ).map { asked.after(step = it).isPersonWithheld }

        assertEquals(
            expected = listOf(true, true, false),
            actual = withheld
        )
    }
}
