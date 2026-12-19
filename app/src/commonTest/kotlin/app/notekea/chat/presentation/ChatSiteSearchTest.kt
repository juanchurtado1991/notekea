package app.notekea.chat.presentation

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.sources.ClippedPage
import app.notekea.chat.domain.sources.SourcePage
import app.notekea.chat.domain.sources.SourceSites
import app.notekea.chat.domain.turn.ReadingReply
import app.notekea.chat.domain.writing.PageProgress
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * "I do not have it, shall I look for it?" (the developer's request of 2026-11-13): a question the notes do not
 * answer is offered the site of the vault's web sources, its pages are listed, and only the ticked ones are clipped.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatSiteSearchTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()
    private val clipped = mutableListOf<String>()

    // A clip waits for it, when set.
    private var held: CompletableDeferred<Unit>? = null

    // No page can be reached: a clip writes nothing.
    private var isOffline = false

    private val pages = listOf(
        SourcePage(
            url = "https://x.org/docs/store",
            about = "Set up a store",
            section = "Web sources/Docs.md"
        ),
        SourcePage(
            url = "https://x.org/docs/payments",
            about = "Take payments",
            section = "Web sources/Docs.md"
        )
    )

    private val sites = object : SourceSites {
        override suspend fun sitesOf(vaultPath: String) = listOf("x.org")

        override suspend fun pagesFor(
            vaultPath: String,
            question: String,
            onProgress: suspend (PageProgress) -> Unit
        ) = pages

        override suspend fun clip(
            vaultPath: String,
            pages: List<SourcePage>,
            onProgress: suspend (PageProgress) -> Unit
        ): List<ClippedPage> {
            held?.await()
            if (isOffline) return emptyList()
            clipped += pages.map { it.url }

            return pages.map {
                ClippedPage(
                    path = RelativePath(value = "Web sources/Docs/Store.md"),
                    text = "A store needs the shop plugin."
                )
            }
        }
    }

    @BeforeTest
    fun setUp() {
        engine.reply = { messages ->
            val asked = messages.first().text

            // The loop finds nothing in the notes; the answer from the pages clipped is written from them.
            val isFromPages = "shop plugin" in messages.last().text

            when {
                asked.startsWith("You say how a request") -> """{"work":"ask","skill":"none"}"""
                asked.startsWith("You work on a task in the person's notes") -> """{"tool":"answer","text":"NOT_FOUND"}"""
                asked.startsWith("Write the answer to the task") && isFromPages -> "Install the **shop plugin**."
                else -> "NOT_FOUND"
            }
        }
    }

    private fun last(viewModel: ChatViewModel): ChatEntry = viewModel.state.value.entries.last()

    private fun TestScope.send(viewModel: ChatViewModel, intent: ChatIntent) {
        viewModel.onIntent(intent = intent)
        advanceUntilIdle()
    }

    @Test
    fun `not found offers the site, lists its pages ticked, and clips only the ones left ticked to answer`() =
        runTest(testDispatcher) {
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
            send(viewModel, ChatIntent.OnQuestionChange(text = "how do I open a store?"))
            send(viewModel, ChatIntent.OnSend)
            val offered = last(viewModel)
            val id = offered.id

            send(viewModel, ChatIntent.OnSiteSearch(id = id))
            val listed = last(viewModel)

            send(
                viewModel,
                ChatIntent.OnSitePageToggle(
                    id = id,
                    url = pages.last().url
                )
            )

            val nothingYet = clipped.toList()
            send(viewModel, ChatIntent.OnSiteClip(id = id))
            val answered = last(viewModel)

            assertEquals(
                expected = listOf<Any?>(
                    TurnOutcome.NOT_FOUND to listOf("x.org"),
                    pages to pages.map { it.url }.toSet(),
                    emptyList<String>(),
                    listOf(pages.first().url),
                    TurnOutcome.ANSWERED to "Install the **shop plugin**."
                ),
                actual = listOf(
                    offered.outcome to offered.sites,
                    listed.sitePages to listed.pickedPages,
                    nothingYet,
                    clipped,
                    answered.outcome to answered.answer
                )
            )
        }

    // Review of the thumbs: a not found judged bad, then answered from the site's pages, kept the thumbs down.
    @Test
    fun `an answer from the site's pages is not judged as the not found before it was`() =
        runTest(testDispatcher) {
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
            send(viewModel, ChatIntent.OnQuestionChange(text = "how do I open a store?"))
            send(viewModel, ChatIntent.OnSend)
            val id = last(viewModel).id

            send(viewModel, ChatIntent.OnFeedback(id = id, isGood = false))
            val judged = last(viewModel).feedback
            send(viewModel, ChatIntent.OnSiteSearch(id = id))
            send(viewModel, ChatIntent.OnSiteClip(id = id))

            assertEquals(
                expected = listOf(false, null),
                actual = listOf(judged?.isGood, last(viewModel).feedback)
            )
        }

    // The code review of 2026-11-13: a suggestion or a question's button clicked mid-answer ran two turns at once.
    @Test
    fun `a suggested question clicked while a turn is answering starts no second turn`() =
        runTest(testDispatcher) {
            val viewModel = chatViewModel(
                engine = engine,
                store = FakeNoteContentStore(),
                index = FakeVectorIndex(),
                embedder = FakeTextEmbedder(),
                runner = FakeActionRunner(),
                history = FakeChatHistoryStore(),
                clipboard = FakeTextClipboard()
            )

            send(viewModel, ChatIntent.OnIndexChange(isReady = true))
            send(viewModel, ChatIntent.OnQuestionChange(text = "how do I open a store?"))
            viewModel.onIntent(intent = ChatIntent.OnSend)
            val answering = viewModel.state.value.entries.last().id

            viewModel.onIntent(
                intent = ChatIntent.OnFollowUp(id = answering, text = "Tell me more")
            )

            val during = viewModel.state.value.entries.size
            advanceUntilIdle()
            send(viewModel, ChatIntent.OnFollowUp(id = answering, text = "Tell me more"))

            assertEquals(
                expected = listOf(1, 2),
                actual = listOf(during, viewModel.state.value.entries.size)
            )
        }

    // The code review of 2026-11-22: a clip of an older turn clicked while the newest answered ran beside it, and
    // took the place of the work Stop ends.
    @Test
    fun `a clip of an older turn clicked while a turn is answering clips nothing`() =
        runTest(testDispatcher) {
            val viewModel = withSites()
            send(viewModel, ChatIntent.OnQuestionChange(text = "how do I open a store?"))
            send(viewModel, ChatIntent.OnSend)
            val older = last(viewModel).id
            send(viewModel, ChatIntent.OnSiteSearch(id = older))
            send(viewModel, ChatIntent.OnQuestionChange(text = "how do I take payments?"))
            viewModel.onIntent(intent = ChatIntent.OnSend)
            viewModel.onIntent(intent = ChatIntent.OnSiteClip(id = older))
            advanceUntilIdle()
            assertEquals(expected = emptyList<String>(), actual = clipped)
        }

    // The code review of 2026-11-22: a clip answer stopped was written as ended again when its work was cancelled.
    @Test
    fun `a clip answer that is stopped stays stopped`() = runTest(testDispatcher) {
        val viewModel = withSites()

        send(viewModel, ChatIntent.OnQuestionChange(text = "how do I open a store?"))
        send(viewModel, ChatIntent.OnSend)
        val id = last(viewModel).id
        send(viewModel, ChatIntent.OnSiteSearch(id = id))

        held = CompletableDeferred()
        viewModel.onIntent(intent = ChatIntent.OnSiteClip(id = id))
        runCurrent()
        send(viewModel, ChatIntent.OnStop)

        assertEquals(
            expected = TurnOutcome.STOPPED,
            actual = last(viewModel).outcome
        )
    }

    // The code review of 2026-12-01: a clip of an older turn was not among the work Stop ends.
    @Test
    fun `Stop ends a clip of an older turn, which then clips nothing`() = runTest(testDispatcher) {
        val viewModel = withSites()
        val older = clipping(viewModel)

        send(viewModel, ChatIntent.OnStop)
        held?.complete(value = Unit)
        advanceUntilIdle()

        val stopped = viewModel.state.value.entries.first { it.id == older }

        assertEquals(
            expected = listOf<Any?>(emptyList<String>(), TurnOutcome.STOPPED),
            actual = listOf(clipped, stopped.outcome)
        )
    }

    // The code review of 2026-12-01: a new question took the place of a clip's work, which Clear then missed, and
    // the clip wrote to the vault after the chat was cleared.
    @Test
    fun `Clear ends a clip of an older turn running beside a new question`() =
        runTest(testDispatcher) {
            val viewModel = withSites()
            clipping(viewModel)
            send(viewModel, ChatIntent.OnQuestionChange(text = "how do I ship?"))
            send(viewModel, ChatIntent.OnSend)
            send(viewModel, ChatIntent.OnClearHistory)
            held?.complete(value = Unit)
            advanceUntilIdle()
            assertEquals(expected = emptyList<String>(), actual = clipped)
        }

    // The code review of 2026-12-01: a clip that reached no page ended as not found, with no error and no retry.
    @Test
    fun `a clip that reaches no page fails, and Retry clips the pages again`() =
        runTest(testDispatcher) {
            val viewModel = withSites()

            send(viewModel, ChatIntent.OnQuestionChange(text = "how do I open a store?"))
            send(viewModel, ChatIntent.OnSend)
            val id = last(viewModel).id
            send(viewModel, ChatIntent.OnSiteSearch(id = id))
            isOffline = true
            send(viewModel, ChatIntent.OnSiteClip(id = id))
            val failed = last(viewModel)
            isOffline = false
            send(viewModel, ChatIntent.OnRetry(id = id))
            val answered = last(viewModel)

            assertEquals(
                expected = listOf<Any?>(
                    TurnOutcome.FAILED,
                    TurnOutcome.ANSWERED,
                    pages.map { it.url }
                ),
                actual = listOf(failed.outcome, answered.outcome, clipped)
            )
        }

    // An older turn not found, its pages listed and being clipped (held), while a newer turn has ended.
    private fun TestScope.clipping(viewModel: ChatViewModel): Long {
        send(viewModel, ChatIntent.OnQuestionChange(text = "how do I open a store?"))
        send(viewModel, ChatIntent.OnSend)
        val older = last(viewModel).id
        send(viewModel, ChatIntent.OnSiteSearch(id = older))
        send(viewModel, ChatIntent.OnQuestionChange(text = "how do I take payments?"))
        send(viewModel, ChatIntent.OnSend)
        held = CompletableDeferred()
        viewModel.onIntent(intent = ChatIntent.OnSiteClip(id = older))
        runCurrent()
        return older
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

    // Review, 2026-12-12 (holdout web 6): a turn whose web was a private person's offers no site to search for them.
    @Test
    fun `a private person not found offers no site`() = runTest(testDispatcher) {
        engine.reply = { messages ->
            val asked = messages.first().text

            val isPersonAsked =
                asked.startsWith("You say whether a request asks to find out about a private")

            when {
                asked.startsWith("You say how a request") -> """{"work":"ask","skill":"none"}"""
                ReadingReply.ASKED in asked -> ReadingReply.of(web = "buscala en google")
                isPersonAsked -> """{"person":"yes"}"""
                asked.startsWith("You work on a task") -> """{"tool":"answer","text":"NOT_FOUND"}"""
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

        send(viewModel, ChatIntent.OnIndexChange(isReady = true))
        send(viewModel, ChatIntent.OnQuestionChange(text = "se llama Marta Ruiz, buscala en google"))
        send(viewModel, ChatIntent.OnSend)
        val entry = last(viewModel)

        assertEquals(
            expected = listOf<Any?>(TurnOutcome.NOT_FOUND, true, emptyList<String>()),
            actual = listOf(entry.outcome, entry.isPersonWithheld, entry.sites)
        )
    }
}
