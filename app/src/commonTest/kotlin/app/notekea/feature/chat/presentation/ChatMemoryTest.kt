package app.notekea.feature.chat.presentation

import app.notekea.core.common.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.feature.chat.domain.ChatExchange
import app.notekea.feature.chat.domain.ChatScope
import app.notekea.feature.chat.domain.CompactChatUseCase
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.conversation.Conversation
import app.notekea.feature.chat.domain.conversation.ConversationMemory
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.model.ChatStep
import app.notekea.feature.chat.presentation.viewmodel.after
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ChatMemoryTest {
    private val engine = FakeLlmEngine().apply {
        reply = { "They asked about arepas and books." }
    }

    private fun chatOf(
        count: Long,
        answer: String
    ): Conversation = Conversation(entriesOf(count, answer).map { it.toTurn() })

    private fun entriesOf(count: Long, answer: String): List<ChatEntry> = (1L..count).map {
        ChatEntry(
            it,
            "question $it",
            ChatScope.VAULT,
            ChatStep.WRITING,
            answer,
            emptyList(),
            null,
            TurnOutcome.ANSWERED,
            null
        )
    }

    @Test
    fun `a compaction that fails forgets no exchange`() = runTest {
        val memory = ConversationMemory(CompactChatUseCase(engine))

        val chat = chatOf(12, "A long answer about the notes. ".repeat(20))

        engine.failure = LlmError.EngineFailed

        assertEquals(chat, memory.compact(chat))
    }

    @Test
    fun `compacting a short chat never fills the memory more`() = runTest {
        engine.reply = { LONG_SUMMARY.repeat(30) }

        val memory = ConversationMemory(CompactChatUseCase(engine))

        val chat = chatOf(3, "Two cups and a half.")

        val before = memory.usageOf(chat)
        val after = memory.compact(chat)

        assertEquals(
            listOf(true, true),
            listOf(memory.usageOf(conversation = after) <= before, after.summary?.endsWith(".") ?: true)
        )
    }

    @Test
    fun `compacting a long chat gives the model only its latest exchanges that fit`() = runTest {
        CompactChatUseCase(llmEngine = engine)(
            (1..100).map {
                ChatExchange("question $it", "A long answer about the notes. ".repeat(20))
            },
            "Earlier they asked about arepas."
        )

        val said = engine.generated
            .last()
            .last()
            .text

        assertEquals(
            listOf(true, true, false, true),
            listOf(
                said.length < 7_000,
                "question 100" in said,
                "question 1\n" in said,
                said.startsWith("Summary so far: Earlier they asked about arepas.")
            )
        )
    }

    @Test
    fun `compacting writes the earlier chat short, in the person's language`() = runTest {
        val written = CompactChatUseCase(llmEngine = engine)(
            listOf(ChatExchange("¿Cuánta agua llevan las arepas?", "Dos tazas y media.")),
            null
        )

        val said = engine.generated
            .last()
            .last()
            .text

        assertEquals(
            listOf(true, true),
            listOf("Person: ¿Cuánta agua llevan las arepas?" in said, written is Outcome.Success)
        )
    }

    @Test
    fun `the last answer is given whole, the ones before it cut`() {
        val memory = ConversationMemory(CompactChatUseCase(engine))
        val answer = "A tip with its page ([site.org](https://site.org/tip)). ".repeat(60)

        val history = memory.historyOf(chatOf(2, answer))

        assertEquals(
            listOf(false, true),
            history.map { exchange ->
                answer.trim() in exchange.reply
            }
        )
    }

    private companion object {
        const val LONG_SUMMARY = "They asked about the arepas, their water, their dough and how long it rests. "
    }
}
