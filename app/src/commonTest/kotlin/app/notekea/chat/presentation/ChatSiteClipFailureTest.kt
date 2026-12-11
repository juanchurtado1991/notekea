package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.plan.PageProgress
import app.notekea.chat.domain.sources.ClippedPage
import app.notekea.chat.domain.sources.SourcePage
import app.notekea.chat.domain.sources.SourceSites
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.model.ModelStatus
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The model failing while it answers from the pages just clipped ends the turn failed, with Retry, and tells the chat
 * (review 2026-12-11: the turn ended as not found, with no error).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatSiteClipFailureTest : ViewModelTestBase() {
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
        ): List<ClippedPage> = listOf(
            ClippedPage(
                path = RelativePath(value = "Web sources/Docs/Store.md"),
                text = "A store needs the shop plugin."
            )
        )
    }

    @Test
    fun `a model that fails on the clipped pages ends the turn failed and tells the chat`() =
        runTest(testDispatcher) {
            engine.reply = { messages ->
                val asked = messages.first().text
                val isFromPages = "shop plugin" in messages.last().text
                if (isFromPages) throw LlmException(error = LlmError.EngineFailed)

                when {
                    asked.startsWith(prefix = ROUTE_ASKED) -> ROUTE
                    asked.startsWith(prefix = LOOP_ASKED) -> NOT_FOUND_ANSWER
                    else -> "NOT_FOUND"
                }
            }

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

            // The model is checked first: a question sent before it is ready is not asked.
            viewModel.onIntent(intent = ChatIntent.OnIndexChange(isReady = true))
            advanceUntilIdle()
            viewModel.onIntent(intent = ChatIntent.OnQuestionChange(text = "how do I open a store?"))
            viewModel.onIntent(intent = ChatIntent.OnSend)
            advanceUntilIdle()
            val id = viewModel.state.value.entries.last().id
            viewModel.onIntent(intent = ChatIntent.OnSiteSearch(id = id))
            advanceUntilIdle()
            viewModel.onIntent(intent = ChatIntent.OnSiteClip(id = id))
            advanceUntilIdle()
            val turn = viewModel.state.value.entries.last()

            assertEquals(
                expected = listOf<Any?>(
                    TurnOutcome.FAILED,
                    ChatError.Model(error = LlmError.EngineFailed),
                    ModelStatus.FAILED
                ),
                actual = listOf(turn.outcome, turn.error, viewModel.state.value.model)
            )
        }

    private companion object {
        const val ROUTE_ASKED = "You say how a request"
        const val LOOP_ASKED = "You work on a task in the person's notes"
        const val ROUTE = """{"work":"ask","skill":"none"}"""
        const val NOT_FOUND_ANSWER = """{"tool":"answer","text":"NOT_FOUND"}"""
    }
}
