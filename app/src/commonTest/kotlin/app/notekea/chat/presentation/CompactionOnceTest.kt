package app.notekea.chat.presentation

import app.notekea.core.presentation.ViewModelHost
import co.touchlab.kermit.Logger
import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.CompactChatUseCase
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.TurnOutcome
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
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.notes.domain.NoteFixtures.VAULT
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

/** A compaction before a late question is the only one: Compact asked meanwhile starts none, and Compacting clears. */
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
            emitAll(fake.generate(messages, options))
        }
    }

    @Test
    fun `Compact asked while the idle compaction runs starts no second one`() = runTest {
        val host = Host(this)
        val keeping = keepingOn(host, COUNT)

        launch { keeping.compactIfIdle() }
        runCurrent()
        keeping.remember(true)
        runCurrent()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(
            listOf<Any>(1, false),
            listOf(fake.generated.size, host.state.value.isCompacting)
        )
    }

    // The Auto-Test on the real app, 2026-11-11: a long chat that failed to compact was compacted after every reply.
    @Test
    fun `a full memory that failed to compact is tried again when asked, not after every reply`() = runTest {
        fake.failure = LlmError.EngineFailed
        gate.complete(Unit)
        val keeping = keepingOn(Host(this), FULL)

        repeat(times = 3) {
            keeping.remember()
            advanceUntilIdle()
        }

        val onItsOwn = fake.generated.size
        keeping.remember(true)
        advanceUntilIdle()

        assertEquals(1 to 2, onItsOwn to fake.generated.size)
    }

    // The review of 2026-12-28: it was tried again after a whole memory more, its middle turns in no summary meanwhile.
    @Test
    fun `it is tried again on its own once as much was said since as the model is shown`() = runTest {
        fake.failure = LlmError.EngineFailed
        gate.complete(Unit)
        val host = Host(this)
        val keeping = keepingOn(host, FULL)

        val tries = (0L..ConversationMemory.TURNS).map { more ->
            host.state.value = ChatState(entries(FULL + more))
            keeping.remember()
            advanceUntilIdle()
            fake.generated.size
        }

        assertEquals(listOf(1, 1, 1, 1, 2), tries)
    }

    // The chat of a vault whose history holds [count] turns, read by [host].
    private suspend fun keepingOn(host: Host, count: Long): ChatKeeping {
        val history = FakeChatHistoryStore()
        history.save(VAULT, Conversation(entries(count).map { it.toTurn() }))

        val keeping = ChatKeeping(
            VAULT,
            history,
            ConversationMemory(CompactChatUseCase(engine)),
            Clock.System,
            ChatHost(host, Logger.withTag("test"))
        )

        host.state.value = ChatState(keeping.load())
        return keeping
    }

    private fun entries(count: Long): List<ChatEntry> = (1L..count).map {
        ChatEntry(
            it,
            "question $it",
            ChatScope.VAULT,
            ChatStep.WRITING,
            "A long answer about the notes. ".repeat(20),
            emptyList(),
            null,
            TurnOutcome.ANSWERED,
            null
        )
    }

    private class Host(private val scope: CoroutineScope) : ViewModelHost<ChatState, ChatEffect> {
        override val state = MutableStateFlow(ChatState())

        override fun reduce(
            transform: (ChatState) -> ChatState
        ) = state.update(transform)

        override fun emit(effect: ChatEffect) = Unit

        override fun launch(
            onError: ((Throwable) -> Unit)?,
            block: suspend () -> Unit
        ): Job = scope.launch { block() }
    }

    private companion object {
        const val COUNT = 12L

        // Turns enough to fill the memory.
        const val FULL = 20L
    }
}
