package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.CompactChatUseCase
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.answer.AnswerStep
import app.notekea.chat.domain.context.WorkContext
import app.notekea.chat.domain.conversation.Conversation
import app.notekea.chat.domain.conversation.ConversationMemory
import app.notekea.chat.presentation.model.ChatEffect
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatState
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.chat.presentation.viewmodel.ChatHost
import app.notekea.chat.presentation.viewmodel.ChatKeeping
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

/**
 * The chat compacted before a question asked after a while is the one compaction running (the review of 2026-12-19,
 * P7): Compact asked meanwhile starts no second one beside it, and Compacting clears when it ends.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CompactionOnceTest {
    private val fake = FakeLlmEngine().apply {
        reply = { "The person asked about their notes." }
    }

    // Each compaction waits for [gate], so another one can be asked while it runs.
    private val gate = CompletableDeferred<Unit>()

    private val engine = object : LlmEngine by fake {
        override fun generate(
            messages: List<ChatMessage>,
            options: GenerationOptions
        ): Flow<String> = flow {
            gate.await()
            emitAll(fake.generate(messages = messages, options = options))
        }
    }

    @Test
    fun `Compact asked while the idle compaction runs starts no second one`() = runTest {
        val history = FakeChatHistoryStore()

        history.save(
            vaultPath = VAULT,
            conversation = Conversation(
                turns = entries().map { it.toTurn() }
            )
        )

        val host = Host(scope = this)

        val keeping = ChatKeeping(
            vaultPath = VAULT,
            historyStore = history,
            memory = ConversationMemory(compactChat = CompactChatUseCase(llmEngine = engine)),
            clock = Clock.System,
            host = host
        )

        var id = 0L

        host.state.value = ChatState(
            entries = keeping.load {
                ++id
            }
        )

        launch { keeping.compactIfIdle() }
        runCurrent()
        keeping.remember(isAsked = true)
        runCurrent()
        gate.complete(value = Unit)
        advanceUntilIdle()

        assertEquals(
            expected = listOf<Any>(1, false),
            actual = listOf(fake.generated.size, host.state.value.isCompacting)
        )
    }

    private fun entries(): List<ChatEntry> = (1L..COUNT).map {
        ChatEntry(
            id = it,
            question = "question $it",
            scope = ChatScope.VAULT,
            step = ChatStep.DONE,
            answer = "A long answer about the notes. ".repeat(n = 20),
            sources = emptyList(),
            scopeName = null,
            outcome = TurnOutcome.ANSWERED,
            error = null
        )
    }

    private class Host(private val scope: CoroutineScope) : ChatHost {
        override val state = MutableStateFlow(value = ChatState())
        override val notes: Collection<NoteEntry> = emptyList()
        override val charts: Collection<RelativePath> = emptyList()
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

    private companion object {
        const val COUNT = 12L
    }
}
