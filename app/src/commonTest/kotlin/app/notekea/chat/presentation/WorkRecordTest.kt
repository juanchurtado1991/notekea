package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.CompactChatUseCase
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.conversation.Conversation
import app.notekea.chat.domain.conversation.ConversationMemory
import app.notekea.chat.domain.conversation.TurnRecord
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.AgentMoveLine
import app.notekea.chat.presentation.model.ChatAction
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.chat.presentation.viewmodel.after
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** The chat remembers what it did, not only what it answered. */
class WorkRecordTest {
    private val memory = ConversationMemory(CompactChatUseCase(FakeLlmEngine()))
    private val contract = RelativePath("Contract/contract.md")

    private fun acted(
        step: ActionStep,
        status: ActionStatus = ActionStatus.DONE,
        problem: ActionProblem? = null
    ) = ChatEntry(
        1,
        "make a table of the contract",
        ChatScope.VAULT,
        ChatStep.WRITING,
        "",
        emptyList(),
        null,
        TurnOutcome.ACTED,
        null,
        ChatAction(status, steps = listOf(step), problem = problem),
        moves = listOf(
            AgentMoveLine("read", "Contract/contract")
        )
    )

    private fun remembered(entry: ChatEntry): String = memory
        .historyOf(Conversation(listOf(entry.toTurn())))
        .single()
        .reply

    @Test
    fun `all that was left out of a card is kept beside its changes`() {
        val task = ActionStep(ActionKind.ADD_TASK, listOf(contract), text = "sign it")
        val leftOut = listOf(ActionProblem.LinkToItself, ActionProblem.DayUnasked(listOf("2027-05-08")))
        val action = acted(task).after(AgentStep.Proposed(listOf(task), "", leftOut)).action

        assertEquals(ChatAction(ActionStatus.PROPOSED, steps = listOf(task), leftOut = leftOut), action)
    }

    @Test
    fun `a note written from notes is remembered as taken from them`() {
        val reply = remembered(
            acted(
                ActionStep(
                    ActionKind.WRITE_FROM_NOTES,
                    listOf(contract),
                    title = "Pros and cons",
                    content = listOf(
                        NoteDraft(
                            RelativePath("Pros and cons.md"),
                            "# Pros and cons\n\nA lease of 12 months."
                        )
                    )
                )
            )
        )

        assertEquals(
            listOf(true, true, true, true),
            listOf(
                reply.startsWith(TurnRecord.MARK),
                "I looked up: read Contract/contract." in reply,
                "I read contract.md and wrote its text from what they say" in reply,
                "A lease of 12 months." in reply
            )
        )
    }

    @Test
    fun `a note written from the request alone is remembered as the model's own example`() {
        val reply = remembered(
            acted(
                ActionStep(ActionKind.CREATE_NOTE, title = "Pros and cons")
            )
        )

        assertEquals(
            true,
            "without reading any note or document: it is my own example" in reply
        )
    }

    // Code review, 2026-11-14: an agent's proposal carries a summary, and with one the record was left out.
    @Test
    fun `a proposal with a summary of its own is remembered with what was read and written too`() {
        val entry = acted(
            step = ActionStep(ActionKind.CREATE_NOTE, title = "Pros and cons")
        ).copy(answer = "I made the table.")

        val reply = remembered(entry)

        assertEquals(
            listOf(true, true, true),
            listOf(
                reply.startsWith("I made the table."),
                TurnRecord.MARK in reply,
                "my own example" in reply
            )
        )
    }

    @Test
    fun `work that failed is remembered as having written nothing`() {
        val reply = remembered(
            acted(
                ActionStep(ActionKind.CREATE_NOTE, title = "Pros and cons"),
                ActionStatus.FAILED,
                ActionProblem.NothingToRead(listOf("contract"))
            )
        )

        assertEquals(
            listOf(true, false),
            listOf(
                "No note was written or changed." in reply,
                "my own example" in reply
            )
        )
    }

    // "Improve the chart" made "FODA 1" (dogfood 2026-12-07): the chart is remembered by its file and by the text the
    // chat wrote of it, not by its JSON, so it can be drawn again in its place.
    @Test
    fun `a chart is remembered by its file and its steps as written`() {
        val reply = remembered(
            acted(
                ActionStep(
                    ActionKind.CREATE_CHART,
                    title = "FODA",
                    text = "## Fortalezas\nConstancia",
                    content = listOf(
                        NoteDraft(
                            RelativePath("CV/FODA.canvas"),
                            "{\"nodes\":[]}"
                        )
                    )
                )
            )
        )

        assertEquals(
            listOf(true, false),
            listOf(
                "make_chart \"FODA\". Its folder: CV. It starts: ## Fortalezas; Constancia" in
                    reply,
                "nodes" in reply
            )
        )
    }

    @Test
    fun `a text the person gave is remembered as theirs, and one written from pages names them`() {
        val given = remembered(
            acted(ActionStep(ActionKind.CREATE_NOTE, title = "Install notes", isGiven = true))
        )

        val fromPages = remembered(
            acted(
                ActionStep(
                    ActionKind.WRITE_FROM_NOTES,
                    title = "Ghost",
                    pages = listOf(ReadPage("https://ghost.dev", "Ghost"))
                )
            )
        )

        assertEquals(
            listOf(true, false, true),
            listOf(
                "Its text is the person's own" in given,
                "my own example" in given,
                "I read https://ghost.dev and wrote its text" in fromPages
            )
        )
    }
}
