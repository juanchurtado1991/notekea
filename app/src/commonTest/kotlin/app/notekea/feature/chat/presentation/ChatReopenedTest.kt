package app.notekea.feature.chat.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.chat.data.ChatHistoryMappers
import app.notekea.feature.chat.domain.ChatScope
import app.notekea.feature.chat.domain.ChatTurn
import app.notekea.feature.chat.domain.FakeChatHistoryStore
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.conversation.Conversation
import app.notekea.feature.chat.domain.conversation.ProposalOutcome
import app.notekea.feature.chat.domain.conversation.ProposedChange
import app.notekea.feature.chat.domain.conversation.TurnAsked
import app.notekea.feature.chat.domain.conversation.TurnItem
import app.notekea.feature.chat.domain.finish.Remembering
import app.notekea.feature.chat.domain.frame.FrameEntry
import app.notekea.feature.chat.domain.turn.Chosen
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.presentation.model.ActionStatus
import app.notekea.feature.chat.presentation.model.AgentMoveLine
import app.notekea.feature.chat.presentation.model.ChatAction
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.viewmodel.ChatViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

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
                    listOf(AgentMoveLine("read", "Contract/contract")),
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

    @Test
    fun `a question back is asked with its options once the chat is opened again, and goes on with its request`() =
        runTest(testDispatcher) {
            val entries = listOf("- 12/01 Berta", "- 12/09 Samuel")
            val log = RelativePath("Clinic/Log.md")
            val lines = entries.associateWith { Chosen(log, FrameEntry(it, "December")) }

            val moved = TurnTask("move the visit in the log")
                .answered("Which one?", "Clinic/Log", listOf("Clinic/Log", "Vet/Log"), Chosen(log), listOf(Chosen(log)))
                .goingOn("to noon")
                .reading(listOf("https://clinic.example/hours"))

            val kept = ChatTurn(
                "to noon",
                ChatScope.VAULT,
                TurnOutcome.ANSWERED,
                "Which one?",
                emptyList(),
                null
            ).copy(asked = TurnAsked(moved, entries, lines, "the visit"))

            history.kept[VAULT] = ChatHistoryMappers.toDomain(ChatHistoryMappers.toStored(Conversation(listOf(kept))))

            val viewModel = started()

            val asked = viewModel.state.value.entries
                .single()

            assertEquals(
                listOf(
                    entries,
                    moved.answered("Which one?", entries[1], entries, lines[entries[1]], lines.values.toList()),
                    Remembering("the visit", listOf(log, log)),
                    kept
                ),
                listOf(asked.options, asked.taskAnswered(entries[1]), asked.remembering, asked.toTurn())
            )
        }

    @Test
    fun `what was chosen is kept with a turn that asks nothing, as its done card left it`() = runTest(testDispatcher) {
        val log = RelativePath("Clinic/Log.md")
        val task = TurnTask("move the visit")
            .answered("Which one?", "- 12/09 Samuel", chosen = Chosen(log, FrameEntry("- 12/09 Samuel")))

        val moved = ActionStep(ActionKind.CHANGE_LINE, listOf(log), line = "- 12/09 Samuel", text = "- 12/11 Samuel")
        history.kept[VAULT] = Conversation(listOf(worked))

        val done = started()
            .state
            .value
            .entries
            .single()
            .copy(task = task, action = ChatAction(ActionStatus.DONE, steps = listOf(moved)))

        val left = listOf(done, done.copy(action = done.action?.copy(status = ActionStatus.UNDONE)))
            .map { ChatHistoryMappers.toStored(Conversation(listOf(it.toTurn()))) }
            .map { ChatHistoryMappers.toDomain(it).turns.single() }
            .map { ChatEntry.of(it, 1) }

        assertEquals(
            listOf("- 12/11 Samuel" to null, "- 12/09 Samuel" to null),
            left.map { entry ->
                entry.task.choices
                    .single()
                    .chosen
                    ?.entry
                    ?.line to entry.askedBack
            }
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
