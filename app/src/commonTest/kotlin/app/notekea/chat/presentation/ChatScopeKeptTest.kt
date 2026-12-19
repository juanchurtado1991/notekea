package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.NoteChunk
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A question asked of the open note keeps that note (the code review of 2026-12-01): its Retry and the requests that
 * follow it are asked of it, though another note is open now.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatScopeKeptTest : ViewModelTestBase() {
    private val store = FakeNoteContentStore()
    private val index = FakeVectorIndex()
    private val embedder = FakeTextEmbedder()
    private val engine = FakeLlmEngine()
    private val notes = mutableListOf<NoteEntry>()

    @BeforeTest
    fun setUp() {
        engine.scoreOf = { _, _ -> 1f }
    }

    @Test
    fun `Retry asks the note the question was asked of, though another is open now`() =
        runTest(testDispatcher) {
            val viewModel = askedOfBeans()
            engine.failure = LlmError.EngineFailed
            val failed = asked(viewModel = viewModel, question = "flour beans")
            engine.failure = null
            looked()
            viewModel.onIntent(intent = ChatIntent.OnActiveNoteChange(path = AREPAS))
            val before = engine.generated.size
            viewModel.onIntent(intent = ChatIntent.OnRetry(id = failed.id))
            advanceUntilIdle()
            val retried = viewModel.state.value.entries.last()

            assertEquals(
                expected = listOf<Any?>(listOf(BEANS), "Black beans", false),
                actual = listOf(
                    retried.sources.map { it.note },
                    retried.scopeName,
                    readsArepas(after = before)
                )
            )
        }

    @Test
    fun `a request that follows a turn is asked of the note that turn was asked of`() =
        runTest(testDispatcher) {
            val viewModel = askedOfBeans()
            looked()
            asked(viewModel = viewModel, question = "flour beans")
            looked()
            val before = engine.generated.size

            viewModel.onIntent(
                intent = ChatIntent.OnFollowUp(
                    id = viewModel.state.value.entries.last().id,
                    text = "flour of plantain"
                )
            )

            advanceUntilIdle()
            val followed = viewModel.state.value.entries.last()

            assertEquals(
                expected = listOf<Any?>(ChatScope.NOTE, "Black beans", false),
                actual = listOf(followed.scope, followed.scopeName, readsArepas(after = before))
            )
        }

    // Whether a prompt after the first [after] holds the arepas' corn: the note not asked of was searched.
    private fun readsArepas(after: Int): Boolean {
        val prompts = engine.generated.drop(n = after)

        return prompts.any { messages ->
            messages.any {
                "corn" in it.text
            }
        }
    }

    private fun TestScope.asked(viewModel: ChatViewModel, question: String): ChatEntry {
        viewModel.onIntent(intent = ChatIntent.OnQuestionChange(text = question))
        viewModel.onIntent(intent = ChatIntent.OnSend)
        advanceUntilIdle()
        return viewModel.state.value.entries.last()
    }

    // The loop of a question: routed as one, a search for flour, the beans' note read, then the answer.
    private fun looked() {
        val calls = ArrayDeque(
            elements = listOf(
                """{"tool":"search","query":"flour"}""",
                """{"tool":"read","note":"Black beans"}""",
                """{"tool":"answer","text":"$BEANS_ANSWER"}"""
            )
        )

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = ROUTER) -> ASK
                asked.startsWith(prefix = CALLS) -> calls.removeFirst()
                else -> BEANS_ANSWER
            }
        }
    }

    // A chat of the arepas' and the beans' notes, the beans' open and This note chosen.
    private suspend fun TestScope.askedOfBeans(): ChatViewModel {
        indexed(path = AREPAS, body = AREPAS_BODY)
        indexed(path = BEANS, body = BEANS_BODY)

        val viewModel = chatViewModel(
            engine = engine,
            store = store,
            index = index,
            embedder = embedder,
            runner = FakeActionRunner(),
            history = FakeChatHistoryStore(),
            clipboard = FakeTextClipboard()
        )

        viewModel.onIntent(intent = ChatIntent.OnNotesChange(notes = notes))
        viewModel.onIntent(intent = ChatIntent.OnIndexChange(isReady = true))
        viewModel.onIntent(intent = ChatIntent.OnActiveNoteChange(path = BEANS))
        viewModel.onIntent(intent = ChatIntent.OnScopeSelect(scope = ChatScope.NOTE))
        advanceUntilIdle()

        return viewModel
    }

    private suspend fun indexed(path: RelativePath, body: String) {
        store.texts[path] = body
        notes += entry(path = path.value)
        val chunk = NoteChunk(path, 0, emptyList(), body.indices, body, tokens = 8)
        val vector = (embedder.embed(texts = listOf(body)) as Outcome.Success).value.single()
        index.put(VAULT, path, listOf(chunk), listOf(vector))
    }

    private companion object {
        const val ROUTER = "You say how a request"
        const val CALLS = "You work on a task in the person's notes"
        const val ASK = """{"work":"ask","skill":"none"}"""
        const val BEANS_ANSWER = "The Black beans note says to soak them overnight [1]."
        val AREPAS = RelativePath(value = "Recipes/Arepas.md")
        val BEANS = RelativePath(value = "Recipes/Black beans.md")
        const val AREPAS_BODY = "Mix corn flour with warm water and salt."
        const val BEANS_BODY = "Soak the beans overnight, then cook them with flour of plantain."
    }
}
