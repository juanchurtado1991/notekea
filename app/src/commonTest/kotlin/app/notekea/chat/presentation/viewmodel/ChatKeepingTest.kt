package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.CompactChatUseCase
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.answer.AnswerStep
import app.notekea.chat.domain.context.WorkContext
import app.notekea.chat.domain.conversation.ConversationMemory
import app.notekea.chat.presentation.model.ChatEffect
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatState
import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.LlmModelInfo
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** What the chat keeps, and the compaction of a chat left for a while. */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatKeepingTest {
    // The model's summaries wait for [opened], so a test can act while one is being written.
    private val opened = CompletableDeferred<Unit>()
    private var summaries = 0

    private val engine = object : LlmEngine {
        override fun generate(
            messages: List<ChatMessage>,
            options: GenerationOptions
        ): Flow<String> = flow {
            summaries++
            opened.await()
            emit(value = "They asked about the notes.")
        }

        override suspend fun countTokens(text: String): Int = text.length / CHARS_PER_TOKEN

        override suspend fun readiness(): Outcome<LlmModelInfo, LlmError> =
            Outcome.Success(value = LlmModelInfo())

        override suspend fun rerank(
            query: String,
            texts: List<String>
        ): Outcome<List<Float>, LlmError> = Outcome.Success(value = texts.map { 0f })
    }

    private class Host(private val scope: CoroutineScope) : ChatHost {
        override val state = MutableStateFlow(value = ChatState())
        override val notes: Collection<NoteEntry> = emptyList()
        override val activeNote: RelativePath? = null
        override val working: WorkContext? = null

        override fun reduce(
            transform: (ChatState) -> ChatState
        ) = state.update(function = transform)

        override fun emit(effect: ChatEffect) = Unit

        override fun launch(block: suspend () -> Unit): Job = scope.launch { block() }

        override fun update(id: Long, change: (ChatEntry) -> ChatEntry) = Unit

        override fun follow(id: Long, step: AnswerStep) = Unit
    }

    // Review 2026-12-11: the compaction before a question asked after a while ran outside [ChatKeeping]'s job, so
    // Compact pressed meanwhile started a second one, side by side.
    @Test
    fun `compact pressed while a chat left for a while compacts starts no second compaction`() =
        runTest {
            val history = FakeChatHistoryStore()
            history.turns[VAULT] = (1..8).map { turnOf(number = it) }
            val host = Host(scope = this)

            val keeping = ChatKeeping(
                vaultPath = VAULT,
                historyStore = history,
                memory = ConversationMemory(compactChat = CompactChatUseCase(llmEngine = engine)),
                clock = FakeClock(currentTime = Instant.parse("2026-12-11T09:00:00Z")),
                host = host
            )

            val entries = keeping.load()
            host.reduce { it.copy(entries = entries) }

            launch { keeping.compactIfIdle() }
            runCurrent()
            keeping.remember(isAsked = true)
            runCurrent()
            opened.complete(value = Unit)
            advanceUntilIdle()

            assertEquals(expected = 1, actual = summaries)
        }

    private fun turnOf(number: Int) = ChatTurn(
        question = "earlier question $number",
        scope = ChatScope.VAULT,
        outcome = TurnOutcome.ANSWERED,
        answer = "An answer about the notes, number $number.",
        sources = emptyList(),
        scopeName = null
    )

    private companion object {
        const val VAULT = "/vaults/Keeping"
        const val CHARS_PER_TOKEN = 4
    }
}
