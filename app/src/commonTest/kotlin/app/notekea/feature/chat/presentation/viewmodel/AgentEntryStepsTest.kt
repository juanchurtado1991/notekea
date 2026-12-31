package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.common.files.RelativePath
import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.feature.chat.domain.ChatError
import app.notekea.feature.chat.domain.ChatScope
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.answer.AnswerSource
import app.notekea.feature.chat.domain.answer.AnswerStep
import app.notekea.feature.chat.domain.prompt.AnswerPrompt
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.understand.WorkKind
import app.notekea.feature.chat.domain.writing.PageProgress
import app.notekea.feature.chat.domain.writing.ReadPage
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.model.ChatGoal
import app.notekea.feature.chat.presentation.model.ChatStep
import kotlin.test.Test
import kotlin.test.assertEquals

class AgentEntryStepsTest {
    private val asked = ChatEntry(
        1,
        "How much did the garden cost?",
        ChatScope.VAULT,
        ChatStep.WRITING,
        "",
        emptyList(),
        null,
        null,
        null
    )

    private fun endedOn(summary: String): List<Any?> {
        val entry = asked.after(AgentStep.Finished(summary))
        return listOf(entry.outcome, entry.answer)
    }

    @Test
    fun `an answer that says what the notes lack beside what they hold is shown`() {
        val partial = "The notes do not give the price, but Garden budget lists $120."

        assertEquals(listOf(TurnOutcome.ANSWERED, partial), endedOn(partial))
    }

    @Test
    fun `no answer, or the not found reply, ends on not found`() {
        assertEquals(
            listOf(TurnOutcome.NOT_FOUND, "", TurnOutcome.NOT_FOUND, ""),
            endedOn(summary = " ") + endedOn(AnswerPrompt.NOT_FOUND)
        )
    }

    @Test
    fun `an answer beside a card is told from a line on its changes, in the history too`() {
        val changes = listOf(ActionStep(ActionKind.ADD_TAG, tag = "später"))
        val answered = asked.after(AgentStep.Proposed(changes, "Frank Herbert.", isAnswer = true))
        val summed = asked.after(AgentStep.Proposed(changes, "Tagged Dune."))
        val stopped = asked.after(AgentStep.Stopped(ActionProblem.NoCards, "Frank Herbert."))
        val lacked = asked.after(AgentStep.Finished("", beside = "Frank Herbert."))
        val entries = listOf(answered, summed, stopped, lacked)

        assertEquals(listOf(true, false, true, true), entries.map { it.isAnswered })

        assertEquals(entries.map { it.isAnswered }, entries.map { ChatEntry.of(it.toTurn(), 2).isAnswered })
    }

    @Test
    fun `an answer beside a question back is over it, and only the question is what was asked`() {
        val entry = asked.after(AgentStep.Asked("Welche Notiz?", listOf("Dune"), beside = "Frank Herbert."))
        assertEquals("Frank Herbert.\n\nWelche Notiz?" to "Welche Notiz?", entry.answer to entry.askedBack)
    }

    @Test
    fun `what is told under a reply is still told when the chat is opened again`() {
        val ends = listOf(
            AgentStep.Finished("It cost 470.", unbacked = listOf("470"), assumed = listOf("1.250 = 1250")),
            AgentStep.Finished("1. Ana", isCut = true, readInPart = listOf("Party")),
            AgentStep.Finished(AnswerPrompt.NOT_FOUND, readInPart = listOf("Party")),
            AgentStep.Finished("", webProblem = WebSearchProblem.OFFLINE),
            AgentStep.Proposed(emptyList(), "", unbacked = listOf("470"), webProblem = WebSearchProblem.BLOCKED)
        ).map { asked.after(it) }

        assertEquals(
            ends.map { listOf(it.unbacked, it.assumed, it.webProblem, it.isCut, it.readInPart) },
            ends
                .map {
                    ChatEntry.of(it.toTurn(), 2)
                }.map { listOf(it.unbacked, it.assumed, it.webProblem, it.isCut, it.readInPart) }
        )

        assertEquals(listOf(false, true, false, false, false), ends.map { it.isCut })
        assertEquals(listOf(0, 1, 1, 0, 0), ends.map { it.readInPart.size })
    }

    @Test
    fun `an answer beside a card, a question or nothing made says that it was cut, and what was read in part`() {
        val party = listOf("Party")

        val ends = listOf(
            AgentStep.Proposed(emptyList(), "1. Ana", isAnswer = true, isCut = true, readInPart = party),
            AgentStep.Asked("Which one?", listOf("Dune"), beside = "1. Ana", isCut = true, readInPart = party),
            AgentStep.Finished("", beside = "1. Ana", isCut = true, readInPart = party),
            AgentStep.Stopped(ActionProblem.NoCards, "1. Ana", isCut = true, readInPart = party)
        )

        val told = ends.map { asked.after(it) }
        assertEquals(ends.map { true to party }, told.map { it.isCut to it.readInPart })
    }

    @Test
    fun `the figures nothing backs reach the chat with the answer`() {
        val answered = asked.after(AgentStep.Finished("It cost 470.", unbacked = listOf("470")))
        val proposed = asked.after(AgentStep.Proposed(emptyList(), "It cost 470.", unbacked = listOf("470")))

        assertEquals(listOf(listOf("470"), listOf("470")), listOf(answered.unbacked, proposed.unbacked))
    }

    @Test
    fun `a turn stopped or failed says no more how far it was`() {
        val clipping = asked.copy(answer = "So far", progress = PageProgress(30, 176))
        val failed = clipping.after(AnswerStep.Failed(ChatError.Search))

        assertEquals(
            listOf(null, null, "So far", TurnOutcome.STOPPED),
            listOf(failed.progress, clipping.stopped().progress, clipping.stopped().answer, clipping.stopped().outcome)
        )
    }

    @Test
    fun `a routed turn takes its goal from its work and its skill's tools`() {
        val goals = listOf(
            AgentStep.Routed(WorkKind.WRITE, setOf("make_cards")),
            AgentStep.Routed(WorkKind.WRITE),
            AgentStep.Routed(WorkKind.ASK)
        ).map { asked.after(it).goal }

        assertEquals(listOf(ChatGoal.CARDS, ChatGoal.WRITE, ChatGoal.LOOK), goals)
    }

    @Test
    fun `an answer shows the web offer its turn decided, and keeps its pages apart`() {
        val note = AnswerSource(
            1,
            RelativePath("Ghost.md"),
            emptyList(),
            IntRange.EMPTY,
            ""
        )

        val page = ReadPage("https://ghost.dev", "Ghost")

        val entries = listOf(
            AgentStep.Finished("A serializer.", sources = listOf(note)),
            AgentStep.Finished("The notes do not say who wrote it.", isWebOffered = true),
            AgentStep.Finished(
                "A serializer.",
                sources = listOf(note),
                pages = listOf(page)
            )
        ).map { asked.after(it) }

        assertEquals(
            listOf(false to emptyList(), true to emptyList(), false to listOf(page)),
            entries.map {
                it.canSearchWeb to it.pages
            }
        )
    }

    @Test
    fun `the not found reply shows the web offer its turn decided`() {
        val offered = listOf(
            AgentStep.Finished(AnswerPrompt.NOT_FOUND),
            AgentStep.Finished(AnswerPrompt.NOT_FOUND, isWebOffered = true)
        ).map { asked.after(it).canSearchWeb }

        assertEquals(listOf(false, true), offered)
    }

    @Test
    fun `a turn whose web was a private person's carries that to the chat`() {
        val withheld = listOf(
            AgentStep.Finished(AnswerPrompt.NOT_FOUND, isPersonWithheld = true),
            AgentStep.Finished("A serializer.", isPersonWithheld = true),
            AgentStep.Finished("A serializer.")
        ).map { asked.after(it).isPersonWithheld }

        assertEquals(listOf(true, true, false), withheld)
    }

    @Test
    fun `a turn whose web could not be reached carries that to the chat, however it ends`() {
        val ends = listOf(
            AgentStep.Finished(AnswerPrompt.NOT_FOUND, webProblem = WebSearchProblem.OFFLINE),
            AgentStep.Finished("Un serializador.", webProblem = WebSearchProblem.BLOCKED),
            AgentStep.Proposed(emptyList(), "", webProblem = WebSearchProblem.OFFLINE)
        )

        assertEquals(
            listOf(WebSearchProblem.OFFLINE, WebSearchProblem.BLOCKED, WebSearchProblem.OFFLINE),
            ends.map { asked.after(it).webProblem }
        )
    }
}
