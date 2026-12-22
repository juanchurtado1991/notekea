package app.notekea.chat.presentation

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.chat.presentation.viewmodel.after
import app.notekea.core.domain.FakeClock
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/**
 * The chat probe of 2026-11-11 in the chat itself: the chat's memory fills, is compacted into a summary, and gives it
 * to the next question, and the talk knows what changed today.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatProbeTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()
    private val runner = FakeActionRunner()

    @BeforeTest
    fun setUp() {
        engine.reply = { messages ->
            val system = messages.first().text

            when {
                system.startsWith("You say how a request") -> TALK
                system.startsWith("Summarize this conversation") -> "They asked about arepas and books."
                else -> "A long answer about the notes. ".repeat(20)
            }
        }
    }

    private val clock = FakeClock(Instant.parse("2026-11-11T09:00:00Z"))

    private fun TestScope.started(): ChatViewModel {
        val viewModel = chatViewModel(
            clock = clock,
            engine = engine,
            store = FakeNoteContentStore(),
            index = FakeVectorIndex(),
            embedder = FakeTextEmbedder(),
            runner = runner,
            history = FakeChatHistoryStore(),
            clipboard = FakeTextClipboard()
        )

        viewModel.onIntent(ChatIntent.OnNotesChange(listOf(entry("Books/Dune.md"))))
        viewModel.onIntent(ChatIntent.OnIndexChange(true))
        advanceUntilIdle()

        return viewModel
    }

    private fun TestScope.asked(viewModel: ChatViewModel, question: String): ChatEntry {
        viewModel.onIntent(ChatIntent.OnQuestionChange(question))
        viewModel.onIntent(ChatIntent.OnSend)
        advanceUntilIdle()
        return viewModel.state.value.entries
            .last()
    }

    @Test
    fun `the memory fills, compacts itself into a summary when full, and gives it to the next question`() =
        runTest(testDispatcher) {
            val viewModel = started()

            val usages = (1..16).map {
                asked(viewModel, "tell me more about the notes, part $it")
                viewModel.state.value.contextUsage
            }

            asked(viewModel, "and the last one?")

            val talk = engine.generated.last { it.first().text.startsWith("You are") }

            val summary = talk.any { it.text.contains("They asked about arepas and books.") }

            assertEquals(
                listOf(true, true, true),
                listOf(
                    usages.first() < usages[5],
                    usages.max() < 1f || usages.last() < usages.max(),
                    summary
                )
            )
        }

    @Test
    fun `compact chat writes the summary when asked, and clear forgets it`() = runTest(testDispatcher) {
        val viewModel = started()

        repeat(4) { asked(viewModel, "question $it") }

        val before = viewModel.state.value.contextUsage
        viewModel.onIntent(ChatIntent.OnCompact)
        advanceUntilIdle()
        val after = viewModel.state.value.contextUsage
        viewModel.onIntent(ChatIntent.OnClearHistory)
        advanceUntilIdle()

        assertEquals(
            listOf(true, 0f),
            listOf(after < before, viewModel.state.value.contextUsage)
        )
    }

    // The developer's goal of 2026-11-11: the chat compacts itself after a while, as a new session.
    @Test
    fun `a chat left for half an hour is compacted before the next question, one asked at once is not`() =
        runTest(testDispatcher) {
            val viewModel = started()

            repeat(4) { asked(viewModel, "question $it") }

            val summaries = {
                engine.generated.count { it.first().text.startsWith("Summarize this conversation") }
            }

            val before = summaries()

            clock.currentTime += kotlin.time.Duration.parse("31m")

            asked(viewModel, "back again")

            val afterIdle = summaries()

            asked(viewModel, "and now?")

            assertEquals(
                listOf(before + 1, before + 1),
                listOf(afterIdle, summaries())
            )
        }

    // The chat probe of 2026-11-11: "going back to the start: how much flour was it?" after ten turns had lost it.
    @Test
    fun `the chat's first exchange is given to a question long after it`() = runTest(testDispatcher) {
        val viewModel = started()

        listOf("how much flour do the arepas take?", "a", "b", "c", "d", "e").forEach {
            asked(viewModel, it)
        }

        asked(
            viewModel,
            "going back to the start: how much flour was it?"
        )

        val talk = engine.generated.last { it.first().text.startsWith("You are") }

        assertEquals(
            true,
            talk.any { it.text == "how much flour do the arepas take?" }
        )
    }

    // The Auto-Test on the real app, 2026-11-11: with a long chat from an earlier session, the ring stayed on
    // Compacting after the replies.
    @Test
    fun `a long chat from an earlier session is compacted, and the ring says the memory again`() =
        runTest(testDispatcher) {
            val history = FakeChatHistoryStore()

            history.turns[app.notekea.core.notes.domain.NoteFixtures.VAULT] = (1..60).map {
                app.notekea.chat.domain.ChatTurn(
                    "earlier question $it",
                    app.notekea.chat.domain.ChatScope.VAULT,
                    TurnOutcome.ANSWERED,
                    "A long answer about the notes. ".repeat(20),
                    emptyList(),
                    null
                )
            }

            val viewModel = chatViewModel(
                engine,
                FakeNoteContentStore(),
                FakeVectorIndex(),
                FakeTextEmbedder(),
                runner,
                history,
                FakeTextClipboard(),
                clock = clock
            )

            viewModel.onIntent(ChatIntent.OnIndexChange(true))
            advanceUntilIdle()

            repeat(3) { asked(viewModel, "question $it") }

            val state = viewModel.state.value

            assertEquals(
                listOf(false, true),
                listOf(state.isCompacting, state.contextUsage < 1f)
            )
        }

    // The comparison with Claude, 2026-11-11: "What did I change today?" was answered "I cannot access your computer".
    @Test
    fun `the talk knows the notes changed today and the last one changed`() = runTest(testDispatcher) {
        clock.currentTime = kotlin
            .time
            .Instant
            .fromEpochMilliseconds(1_800_000_000_000L)

        val viewModel = started()

        viewModel.onIntent(
            ChatIntent.OnNotesChange(
                listOf(
                    entry("Books/Dune.md"),
                    entry(
                        "Recipes/Old.md",
                        -THREE_DAYS
                    )
                )
            )
        )

        asked(viewModel, "What did I change today?")

        val talk = engine.generated
            .last()
            .first()
            .text

        assertEquals(
            true,
            "Notes changed today: Books/Dune. The last changed note is Books/Dune" in
                talk
        )
    }

    private companion object {
        const val THREE_DAYS = 3L * 24 * 60 * 60 * 1_000
        const val TALK = """{"work":"talk","skill":"none"}"""
    }
}
