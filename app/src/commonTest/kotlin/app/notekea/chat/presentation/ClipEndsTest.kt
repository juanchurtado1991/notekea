package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.sources.ClippedPage
import app.notekea.chat.domain.sources.SourcePage
import app.notekea.chat.domain.sources.SourceSites
import app.notekea.chat.domain.writing.PageProgress
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** How a clip of the vault's web sources ends when it does not answer (the review of 2026-12-19, L5 and P5). */
@OptIn(ExperimentalCoroutinesApi::class)
class ClipEndsTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()

    private val page = SourcePage(
        url = "https://x.org/docs/store",
        about = "Set up a store",
        section = "Web sources/Docs.md"
    )

    private val sites = object : SourceSites {
        override suspend fun sitesOf(vaultPath: String) = listOf("x.org")

        override suspend fun pagesFor(
            vaultPath: String,
            question: String,
            onProgress: suspend (PageProgress) -> Unit
        ) = listOf(page)

        override suspend fun clip(
            vaultPath: String,
            pages: List<SourcePage>,
            onProgress: suspend (PageProgress) -> Unit
        ): List<ClippedPage> {
            held?.await()

            return pages.map {
                ClippedPage(
                    path = RelativePath(value = "Web sources/Docs/Store.md"),
                    text = "A store needs the shop plugin."
                )
            }
        }
    }

    // A clip waits for it, when set.
    private var held: CompletableDeferred<Unit>? = null

    // Whether the model fails on the answer from the pages clipped.
    private var failsOnPages = false

    @BeforeTest
    fun setUp() {
        engine.reply = { messages ->
            val asked = messages.first().text
            val isFromPages = "shop plugin" in messages.last().text

            when {
                asked.startsWith(prefix = ROUTER) -> """{"work":"ask","skill":"none"}"""
                asked.startsWith(prefix = CALLS) -> """{"tool":"answer","text":"NOT_FOUND"}"""
                isFromPages && failsOnPages -> throw LlmException(error = LlmError.EngineFailed)
                isFromPages -> "Install the **shop plugin**."
                else -> "NOT_FOUND"
            }
        }
    }

    @Test
    fun `a model that fails on the answer from the pages clipped ends the turn as its failure`() =
        runTest(testDispatcher) {
            failsOnPages = true
            val viewModel = withSites()
            val clipped = clipped(viewModel = viewModel)

            assertEquals(
                expected = TurnOutcome.FAILED to ChatError.Model(error = LlmError.EngineFailed),
                actual = clipped.outcome to clipped.error
            )
        }

    @Test
    fun `a model that fails on the answer from the pages clipped shows on the model as a turn's failure does`() =
        runTest(testDispatcher) {
            failsOnPages = true
            val viewModel = withSites()
            clipped(viewModel = viewModel)

            assertEquals(
                expected = ModelReadiness.of(error = LlmError.EngineFailed),
                actual = viewModel.state.value.model
            )
        }

    @Test
    fun `a clip stopped before it answered keeps its pages, which clip again`() =
        runTest(testDispatcher) {
            val viewModel = withSites()
            held = CompletableDeferred()
            clipped(viewModel = viewModel)
            send(viewModel, ChatIntent.OnStop)
            val stopped = viewModel.state.value.entries.last()
            held = null
            send(viewModel, ChatIntent.OnSiteClip(id = stopped.id))

            assertEquals(
                expected = listOf<Any?>(TurnOutcome.STOPPED, listOf(page), TurnOutcome.ANSWERED),
                actual = listOf(
                    stopped.outcome,
                    stopped.sitePages,
                    viewModel.state.value.entries.last().outcome
                )
            )
        }

    // A turn not found, its site's pages listed, and the ones ticked clipped.
    private fun TestScope.clipped(viewModel: ChatViewModel): ChatEntry {
        send(viewModel, ChatIntent.OnQuestionChange(text = "how do I open a store?"))
        send(viewModel, ChatIntent.OnSend)
        val id = viewModel.state.value.entries.last().id
        send(viewModel, ChatIntent.OnSiteSearch(id = id))
        send(viewModel, ChatIntent.OnSiteClip(id = id))
        return viewModel.state.value.entries.last()
    }

    private fun TestScope.send(viewModel: ChatViewModel, intent: ChatIntent) {
        viewModel.onIntent(intent = intent)
        advanceUntilIdle()
    }

    private fun TestScope.withSites(): ChatViewModel {
        val viewModel = chatViewModel(
            engine = engine,
            store = FakeNoteContentStore(),
            index = FakeVectorIndex(),
            embedder = FakeTextEmbedder(),
            runner = FakeActionRunner(),
            history = FakeChatHistoryStore(),
            clipboard = FakeTextClipboard(),
            sourceSites = sites
        )

        send(viewModel, ChatIntent.OnIndexChange(isReady = true))
        return viewModel
    }

    private companion object {
        const val ROUTER = "You say how a request"
        const val CALLS = "You work on a task in the person's notes"
    }
}
