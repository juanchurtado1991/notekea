package app.notekea.feature.chat.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.index.FakeVectorIndex
import app.notekea.core.notes.domain.index.putBody
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.chat.domain.ChatScope
import app.notekea.feature.chat.domain.turn.RouteReply
import app.notekea.feature.chat.presentation.model.ChatIntent
import app.notekea.feature.chat.presentation.viewmodel.ChatViewModel
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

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
    fun `Retry asks the note the question was asked of, though another is open now`() = runTest(testDispatcher) {
        val viewModel = askedOfBeans()
        engine.failure = LlmError.EngineFailed
        val failed = ask(viewModel, "flour beans")
        engine.failure = null
        looked()
        viewModel.onIntent(ChatIntent.OnActiveNoteChange(AREPAS))
        val before = engine.generated.size
        viewModel.onIntent(ChatIntent.OnRetry(failed.id))
        advanceUntilIdle()
        val retried = viewModel.state.value.entries
            .last()

        assertEquals(
            listOf<Any?>(listOf(BEANS), "Black beans", false),
            listOf(
                retried.sources.map { it.note },
                retried.scopeName,
                readsArepas(before)
            )
        )
    }

    @Test
    fun `a request that follows a turn is asked of the note that turn was asked of`() = runTest(testDispatcher) {
        val viewModel = askedOfBeans()
        looked()
        ask(viewModel, "flour beans")
        looked()
        val before = engine.generated.size

        viewModel.onIntent(
            ChatIntent.OnFollowUp(
                viewModel.state.value.entries
                    .last()
                    .id,
                "flour of plantain"
            )
        )

        advanceUntilIdle()
        val followed = viewModel.state.value.entries
            .last()

        assertEquals(
            listOf<Any?>(ChatScope.NOTE, "Black beans", false),
            listOf(followed.scope, followed.scopeName, readsArepas(before))
        )
    }

    private fun readsArepas(after: Int): Boolean {
        val prompts = engine.generated.drop(after)

        return prompts.any { messages ->
            messages.any {
                "corn" in it.text
            }
        }
    }

    private fun looked() {
        val calls = ArrayDeque(
            listOf(
                """{"tool":"search","query":"flour"}""",
                """{"tool":"read","note":"Black beans"}""",
                """{"tool":"answer","text":"$BEANS_ANSWER"}"""
            )
        )

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> ASK
                asked.startsWith(LOOP_PROMPT) -> calls.removeFirst()
                else -> BEANS_ANSWER
            }
        }
    }

    private suspend fun TestScope.askedOfBeans(): ChatViewModel {
        indexed(AREPAS, AREPAS_BODY)
        indexed(BEANS, BEANS_BODY)

        val viewModel = chatViewModel(engine, store, index, embedder)

        viewModel.onIntent(ChatIntent.OnNotesChange(notes))
        viewModel.onIntent(ChatIntent.OnIndexChange(true))
        viewModel.onIntent(ChatIntent.OnActiveNoteChange(BEANS))
        viewModel.onIntent(ChatIntent.OnScopeSelect(ChatScope.NOTE))
        advanceUntilIdle()

        return viewModel
    }

    private suspend fun indexed(path: RelativePath, body: String) {
        store.texts[path] = body
        notes += entry(path.value)
        index.putBody(embedder, path, body)
    }

    private companion object {
        val ASK = RouteReply.of("ask")
        const val BEANS_ANSWER = "The Black beans note says to soak them overnight [1]."
        val AREPAS = RelativePath("Recipes/Arepas.md")
        val BEANS = RelativePath("Recipes/Black beans.md")
        const val AREPAS_BODY = "Mix corn flour with warm water and salt."
        const val BEANS_BODY = "Soak the beans overnight, then cook them with flour of plantain."
    }
}
