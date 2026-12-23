package app.notekea.chat.presentation

import app.notekea.chat.data.ChatHistoryMappers
import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.conversation.Conversation
import app.notekea.chat.domain.conversation.ProposalOutcome
import app.notekea.chat.domain.conversation.ProposedChange
import app.notekea.chat.domain.conversation.TurnAsked
import app.notekea.chat.domain.conversation.TurnItem
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.presentation.model.AgentMoveLine
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The chat opened again knows what it looked up and proposed and how that ended; a turn cut by closing the app is
 * stopped.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatReopenedTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()
    private val history = FakeChatHistoryStore()

    private val worked = ChatTurn(
        "make a table of the contract",
        ChatScope.VAULT,
        TurnOutcome.ACTED,
        listOf(
            TurnItem.Call("read", "Contract/contract"),
            TurnItem.Proposal(
                listOf(
                    ProposedChange(
                        ActionKind.WRITE_FROM_NOTES,
                        listOf(RelativePath("Contract/contract.md")),
                        "| Pros | Cons |",
                        "Pros and cons"
                    )
                ),
                ProposalOutcome.CANCELLED,
                null
            )
        ),
        null
    )

    private fun TestScope.started(): ChatViewModel = ready(chatViewModel(engine, history = history), emptyList())

    @Test
    fun `a chat opened again shows what it looked up and how its proposal ended, and keeps them`() =
        runTest(testDispatcher) {
            history.kept[VAULT] = Conversation(listOf(worked))
            val viewModel = started()

            val shown = viewModel.state.value.entries
                .single()

            ask(viewModel, "hello")

            assertEquals(
                listOf(
                    listOf(
                        AgentMoveLine("read", "Contract/contract")
                    ),
                    ProposalOutcome.CANCELLED,
                    worked
                ),
                listOf(
                    shown.moves,
                    shown.proposal?.outcome,
                    history.turns.getValue(VAULT).first()
                )
            )
        }

    @Test
    fun `asked after it is opened again, the model is told the summary and what the chat did`() =
        runTest(testDispatcher) {
            history.kept[VAULT] = Conversation(
                listOf(worked.copy("an older question"), worked),
                "They asked about the lease.",
                1
            )

            val viewModel = started()

            ask(viewModel, "did you make that table up?")

            val told = engine.generated.joinToString("\n") { messages ->
                messages.joinToString("\n") { it.text }
            }

            assertEquals(
                listOf(true, true, false),
                listOf(
                    "They asked about the lease." in told,
                    "I looked up: read Contract/contract. The person cancelled it." in told,
                    "an older question" in told
                )
            )
        }

    // The question stood there with nothing to click, and what was typed under it was a new request.
    @Test
    fun `a question back is asked with its options once the chat is opened again, and goes on with its request`() =
        runTest(testDispatcher) {
            val entries = listOf("- 12/01 Berta", "- 12/09 Samuel")

            val moved = TurnTask("move the visit in the log")
                .answered("Which one?", "Clinic/Log", listOf("Clinic/Log", "Vet/Log"))
                .goingOn("to noon")

            val kept = ChatTurn(
                "to noon",
                ChatScope.VAULT,
                TurnOutcome.ANSWERED,
                "Which one?",
                emptyList(),
                null
            ).copy(asked = TurnAsked(moved, entries))

            history.kept[VAULT] = ChatHistoryMappers.toDomain(
                ChatHistoryMappers.toDto(Conversation(listOf(kept)))
            )

            val viewModel = started()

            val asked = viewModel.state.value.entries
                .single()

            assertEquals(
                listOf(entries, moved.answered("Which one?", entries[1], entries), kept),
                listOf(asked.options, asked.taskAnswered(entries[1]), asked.toTurn())
            )
        }

    @Test
    fun `a question is kept from the moment it is asked, as stopped until it is answered`() = runTest(testDispatcher) {
        val keptWhileAnswering = mutableListOf<TurnOutcome?>()

        engine.reply = {
            keptWhileAnswering += history.turns[VAULT]?.lastOrNull()?.outcome
            "Hello."
        }

        val viewModel = started()

        ask(viewModel, "hello")

        assertEquals(
            listOf(TurnOutcome.STOPPED, true),
            listOf(
                keptWhileAnswering.first(),
                history.turns
                    .getValue(VAULT)
                    .single()
                    .outcome != TurnOutcome.STOPPED
            )
        )
    }
}
