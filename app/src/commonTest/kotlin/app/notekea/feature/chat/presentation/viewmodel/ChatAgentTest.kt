package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.LlmModelInfo
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.actions.FakeActionRunner
import app.notekea.feature.chat.domain.turn.RouteReply
import app.notekea.feature.chat.presentation.ask
import app.notekea.feature.chat.presentation.chatViewModel
import app.notekea.feature.chat.presentation.model.ActionStatus
import app.notekea.feature.chat.presentation.model.AgentMoveLine
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.ready
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ChatAgentTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()
    private val runner = FakeActionRunner()
    private val store = FakeNoteContentStore()
    private val calls = ArrayDeque<String>()
    private var route = ORGANIZE

    @BeforeTest
    fun setUp() {
        store.texts[RelativePath("Books/Dune.md")] = "Dune is a novel."

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> route
                asked.startsWith(LOOP_PROMPT) -> calls.removeFirst()
                asked.startsWith(OVERVIEW_PROMPT) -> "Books, mostly science fiction."
                asked.startsWith("Write the answer to the task") -> "NOT_FOUND"
                else -> "Hello."
            }
        }
    }

    private fun TestScope.started(): ChatViewModel {
        engine.readiness = Outcome.Success(LlmModelInfo())

        return ready(chatViewModel(engine, store, runner = runner), listOf(entry("Books/Dune.md")))
    }

    private fun TestScope.asked(viewModel: ChatViewModel, request: String = "tag Dune with scifi"): ChatEntry =
        ask(viewModel, request)

    @Test
    fun `the agent lists its moves and ends on a card, and nothing is written before it is confirmed`() =
        runTest(testDispatcher) {
            calls += """{"tool":"read","note":"Dune"}"""
            calls += """{"tool":"add_tag","notes":["Books/Dune"],"tag":"scifi"}"""
            calls += """{"tool":"propose","summary":"Tag Dune."}"""

            val entry = asked(started())

            assertEquals(
                listOf<Any?>(
                    listOf("read", "add_tag"),
                    ActionStatus.PROPOSED,
                    "Tag Dune.",
                    0
                ),
                listOf(
                    entry.moves.map { it.move },
                    entry.action?.status,
                    entry.answer,
                    runner.ran.size
                )
            )
        }

    @Test
    fun `the vault's overview is the chat's own reply, with no move of the agent`() = runTest(testDispatcher) {
        route = RouteReply.of("overview")

        val entry = asked(started(), "me podes contar de que tratan las notas?")

        assertEquals(
            listOf<Any?>("Books, mostly science fiction.", emptyList<AgentMoveLine>()),
            listOf(entry.answer, entry.moves)
        )
    }

    @Test
    fun `an agent that finds nothing ends on the not found reply, not its own words`() = runTest(testDispatcher) {
        route = RouteReply.of("ask")
        calls += """{"tool":"search","query":"dentist"}"""
        calls += """{"tool":"read","note":"Dune"}"""
        calls += """{"tool":"answer","text":"No dentist appointment was found in your notes."}"""

        val entry = asked(started(), "When is my dentist appointment?")

        assertEquals(listOf<Any?>(TurnOutcome.NOT_FOUND, ""), listOf(entry.outcome, entry.answer))
    }

    private companion object {
        val ORGANIZE = RouteReply.of("organize")
        const val OVERVIEW_PROMPT = "You are the assistant of Notekea, a notes app. Say"
    }
}
