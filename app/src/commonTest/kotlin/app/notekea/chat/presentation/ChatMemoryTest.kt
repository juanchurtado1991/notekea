package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatExchange
import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.CompactChatUseCase
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.conversation.Conversation
import app.notekea.chat.domain.conversation.ConversationMemory
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.chat.presentation.viewmodel.after
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The chat's memory compacted (the developer's goal of 2026-11-11, and what the Auto-Test on the real app found): a
 * summary that fits the model, never longer than what it replaces, and a failure that does not leave it full.
 */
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
            ChatStep.DONE,
            answer,
            emptyList(),
            null,
            TurnOutcome.ANSWERED,
            null
        )
    }

    // The Auto-Test on the real app, 2026-11-11: a long chat from an earlier session failed to compact, stayed full,
    // and was compacted again after every reply, the ring stuck on Compacting.
    @Test
    fun `a compaction that fails forgets the older exchanges, so the memory empties`() = runTest {
        val memory = ConversationMemory(CompactChatUseCase(engine))

        val chat = chatOf(
            12,
            "A long answer about the notes. ".repeat(20)
        )

        val before = memory.usageOf(chat)
        engine.failure = LlmError.EngineFailed
        val after = memory.compact(chat)

        assertEquals(
            listOf(null, true),
            listOf(after.summary, memory.usageOf(conversation = after) < before / 2)
        )
    }

    // The Auto-Test on the real app, 2026-11-11: Compact chat on three short exchanges raised the ring.
    @Test
    fun `compacting a short chat never fills the memory more`() = runTest {
        engine.reply = { LONG_SUMMARY.repeat(30) }

        val memory = ConversationMemory(CompactChatUseCase(engine))

        val chat = chatOf(3, "Two cups and a half.")

        val before = memory.usageOf(chat)
        val after = memory.compact(chat)

        assertEquals(
            listOf(true, true),
            listOf(
                memory.usageOf(conversation = after) <= before,
                after.summary?.endsWith(".") ?: true
            )
        )
    }

    @Test
    fun `compacting a long chat gives the model only its latest exchanges that fit`() = runTest {
        CompactChatUseCase(llmEngine = engine)(
            (1..100).map {
                ChatExchange(
                    "question $it",
                    "A long answer about the notes. ".repeat(20)
                )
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
            listOf(
                ChatExchange(
                    "¿Cuánta agua llevan las arepas?",
                    "Dos tazas y media."
                )
            ),
            null
        )

        val said = engine.generated
            .last()
            .last()
            .text

        assertEquals(
            listOf(true, true),
            listOf(
                "Person: ¿Cuánta agua llevan las arepas?" in said,
                written is Outcome.Success
            )
        )
    }

    // Suite3 web 5 of 2026-12-13: "add it to my garden plan" of a web answer of five tips had its first 400
    // characters, one tip and no link; the answer before it may stay cut.
    @Test
    fun `the last answer is given whole, the ones before it cut`() {
        val memory = ConversationMemory(CompactChatUseCase(engine))
        val answer = "A tip with its page ([site.org](https://site.org/tip)). ".repeat(15)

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
