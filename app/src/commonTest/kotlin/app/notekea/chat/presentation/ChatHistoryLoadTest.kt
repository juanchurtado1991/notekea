package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatHistoryStore
import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.conversation.Conversation
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A question asked while the chat of an earlier session is still being read (review 2026-12-11): it took the first
 * id, before the turns read, and its write could replace the history with that one turn.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatHistoryLoadTest : ViewModelTestBase() {
    private val kept = FakeChatHistoryStore()

    // The history is read only once [read] completes, as a slow disk reads it.
    private val read = CompletableDeferred<Unit>()

    private val slowHistory = object : ChatHistoryStore {
        override suspend fun load(vaultPath: String): Conversation {
            read.await()
            return kept.load(vaultPath = vaultPath)
        }

        override suspend fun save(vaultPath: String, conversation: Conversation) =
            kept.save(vaultPath = vaultPath, conversation = conversation)

        override suspend fun clear(vaultPath: String) = kept.clear(vaultPath = vaultPath)
    }

    @Test
    fun `a question asked before the history is read comes after its turns and keeps them`() =
        runTest(testDispatcher) {
            kept.turns[VAULT] = (1..3).map { turnOf(question = "earlier question $it") }
            val engine = FakeLlmEngine()

            engine.reply = { messages ->
                val isRoute = messages.first().text.startsWith(prefix = ROUTE_ASKED)
                if (isRoute) TALK else "Hello again."
            }

            val viewModel = chatViewModel(
                engine = engine,
                store = FakeNoteContentStore(),
                index = FakeVectorIndex(),
                embedder = FakeTextEmbedder(),
                runner = FakeActionRunner(),
                history = slowHistory,
                clipboard = FakeTextClipboard()
            )

            viewModel.onIntent(intent = ChatIntent.OnIndexChange(isReady = true))
            advanceUntilIdle()
            viewModel.onIntent(intent = ChatIntent.OnQuestionChange(text = "hello"))
            viewModel.onIntent(intent = ChatIntent.OnSend)
            advanceUntilIdle()
            read.complete(value = Unit)
            advanceUntilIdle()
            val ids = viewModel.state.value.entries.map { it.id }

            assertEquals(
                expected = listOf<Any?>(
                    ids.sorted(),
                    listOf("earlier question 1", "earlier question 2", "earlier question 3", "hello")
                ),
                actual = listOf(ids, kept.turns[VAULT]?.map { it.question })
            )
        }

    private fun turnOf(question: String) = ChatTurn(
        question = question,
        scope = ChatScope.VAULT,
        outcome = TurnOutcome.ANSWERED,
        answer = "An earlier answer.",
        sources = emptyList(),
        scopeName = null
    )

    private companion object {
        const val ROUTE_ASKED = "You say how a request"
        const val TALK = """{"work":"talk","skill":"none"}"""
    }
}
