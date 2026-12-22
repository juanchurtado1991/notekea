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
            return kept.load(vaultPath)
        }

        override suspend fun save(vaultPath: String, conversation: Conversation) = kept.save(vaultPath, conversation)

        override suspend fun clear(vaultPath: String) = kept.clear(vaultPath)
    }

    @Test
    fun `a question asked before the history is read comes after its turns and keeps them`() = runTest(testDispatcher) {
        kept.turns[VAULT] = (1..3).map { turnOf("earlier question $it") }
        val engine = FakeLlmEngine()
        engine.reply = { "Hello again." }

        val viewModel = chatViewModel(
            engine,
            FakeNoteContentStore(),
            FakeVectorIndex(),
            FakeTextEmbedder(),
            FakeActionRunner(),
            slowHistory,
            FakeTextClipboard()
        )

        viewModel.onIntent(ChatIntent.OnIndexChange(true))
        advanceUntilIdle()
        viewModel.onIntent(ChatIntent.OnQuestionChange("hello"))
        viewModel.onIntent(ChatIntent.OnSend)
        advanceUntilIdle()
        read.complete(Unit)
        advanceUntilIdle()
        val ids = viewModel.state.value.entries
            .map { it.id }

        assertEquals(
            listOf<Any?>(
                ids.sorted(),
                listOf("earlier question 1", "earlier question 2", "earlier question 3", "hello")
            ),
            listOf(ids, kept.turns[VAULT]?.map { it.question })
        )
    }

    private fun turnOf(question: String) = ChatTurn(
        question,
        ChatScope.VAULT,
        TurnOutcome.ANSWERED,
        "An earlier answer.",
        emptyList(),
        null
    )
}
