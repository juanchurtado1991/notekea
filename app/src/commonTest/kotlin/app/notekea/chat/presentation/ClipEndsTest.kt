package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.sources.FakeSourceSites
import app.notekea.chat.domain.sources.SourcePage
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** How a clip of the vault's web sources ends when it does not answer. */
@OptIn(ExperimentalCoroutinesApi::class)
class ClipEndsTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()

    private val page = SourcePage(
        "https://x.org/docs/store",
        "Set up a store",
        "Web sources/Docs.md"
    )

    private val sites = FakeSourceSites(listOf(page))

    // Whether the model fails on the answer from the pages clipped.
    private var failsOnPages = false

    @BeforeTest
    fun setUp() {
        engine.reply = { messages ->
            val asked = messages.first().text
            val isFromPages = "shop plugin" in messages.last().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("ask")
                asked.startsWith(LOOP_PROMPT) -> """{"tool":"answer","text":"NOT_FOUND"}"""
                isFromPages && failsOnPages -> throw LlmException(LlmError.EngineFailed)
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
            val clipped = clipped(viewModel)

            assertEquals(
                TurnOutcome.FAILED to ChatError.Model(LlmError.EngineFailed),
                clipped.outcome to clipped.error
            )
        }

    @Test
    fun `a model that fails on the answer from the pages clipped shows on the model as a turn's failure does`() =
        runTest(testDispatcher) {
            failsOnPages = true
            val viewModel = withSites()
            clipped(viewModel)

            assertEquals(
                ModelReadiness.of(LlmError.EngineFailed),
                viewModel.state.value.model
            )
        }

    @Test
    fun `a clip stopped before it answered keeps its pages, which clip again`() = runTest(testDispatcher) {
        val viewModel = withSites()
        sites.held = CompletableDeferred()
        clipped(viewModel)
        send(viewModel, ChatIntent.OnStop)
        val stopped = viewModel.state.value.entries
            .last()
        sites.held = null
        send(viewModel, ChatIntent.OnSiteClip(stopped.id))

        assertEquals(
            listOf<Any?>(TurnOutcome.STOPPED, listOf(page), TurnOutcome.ANSWERED),
            listOf(
                stopped.outcome,
                stopped.sitePages,
                viewModel.state.value.entries
                    .last()
                    .outcome
            )
        )
    }

    // A turn not found, its site's pages listed, and the ones ticked clipped.
    private fun TestScope.clipped(viewModel: ChatViewModel): ChatEntry {
        val id = ask(viewModel, "how do I open a store?").id
        send(viewModel, ChatIntent.OnSiteSearch(id))
        send(viewModel, ChatIntent.OnSiteClip(id))
        return viewModel.state.value.entries
            .last()
    }

    private fun TestScope.withSites(): ChatViewModel = ready(chatViewModel(engine, sourceSites = sites))
}
