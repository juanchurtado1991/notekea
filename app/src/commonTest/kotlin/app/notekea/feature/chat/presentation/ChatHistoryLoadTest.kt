package app.notekea.feature.chat.presentation

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.chat.domain.ChatHistoryStore
import app.notekea.feature.chat.domain.ChatScope
import app.notekea.feature.chat.domain.ChatTurn
import app.notekea.feature.chat.domain.FakeChatHistoryStore
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.conversation.Conversation
import app.notekea.feature.chat.presentation.model.ChatIntent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ChatHistoryLoadTest : ViewModelTestBase() {
    private val kept = FakeChatHistoryStore()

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

        val viewModel = ready(chatViewModel(engine, history = slowHistory))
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
