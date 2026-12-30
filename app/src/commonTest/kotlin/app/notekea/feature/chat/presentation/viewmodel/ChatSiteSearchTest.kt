package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.core.web.domain.PageProblem
import app.notekea.feature.chat.domain.ChatScope
import app.notekea.feature.chat.domain.ChatTurn
import app.notekea.feature.chat.domain.FakeChatHistoryStore
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.conversation.Conversation
import app.notekea.feature.chat.domain.conversation.TurnAsked
import app.notekea.feature.chat.domain.sources.FakeSourceSites
import app.notekea.feature.chat.domain.sources.SourcePage
import app.notekea.feature.chat.domain.turn.ReadingReply
import app.notekea.feature.chat.domain.turn.RouteReply
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.presentation.ask
import app.notekea.feature.chat.presentation.chatViewModel
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.model.ChatIntent
import app.notekea.feature.chat.presentation.ready
import app.notekea.feature.chat.presentation.send
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ChatSiteSearchTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()

    private val pages = listOf(
        SourcePage(
            "https://x.org/docs/store",
            "Set up a store",
            "Web sources/Docs.md"
        ),
        SourcePage(
            "https://x.org/docs/payments",
            "Take payments",
            "Web sources/Docs.md"
        )
    )

    private val sites = FakeSourceSites(pages)

    @BeforeTest
    fun setUp() {
        engine.reply = { messages ->
            val asked = messages.first().text

            val isFromPages = "shop plugin" in messages.last().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("ask")
                asked.startsWith(LOOP_PROMPT) -> """{"tool":"answer","text":"NOT_FOUND"}"""
                asked.startsWith("Write the answer to the task") && isFromPages -> "Install the **shop plugin**."
                else -> "NOT_FOUND"
            }
        }
    }

    private fun last(viewModel: ChatViewModel): ChatEntry = viewModel.state.value.entries
        .last()

    @Test
    fun `not found offers the site, lists its pages ticked, and clips only the ones left ticked to answer`() =
        runTest(testDispatcher) {
            val viewModel = ready(chatViewModel(engine, sourceSites = sites))
            val offered = ask(viewModel, "how do I open a store?")
            val id = offered.id

            send(viewModel, ChatIntent.OnSiteSearch(id))
            val listed = last(viewModel)

            send(viewModel, ChatIntent.OnSitePageToggle(id, pages.last().url))

            val nothingYet = sites.clipped.toList()
            send(viewModel, ChatIntent.OnSiteClip(id))
            val answered = last(viewModel)

            assertEquals(
                listOf<Any?>(
                    TurnOutcome.NOT_FOUND to listOf("x.org"),
                    pages to pages.map { it.url }.toSet(),
                    emptyList<String>(),
                    listOf(pages.first().url),
                    TurnOutcome.ANSWERED to "Install the **shop plugin**."
                ),
                listOf(
                    offered.outcome to offered.sites,
                    listed.sitePages to listed.pickedPages,
                    nothingYet,
                    sites.clipped,
                    answered.outcome to answered.answer
                )
            )
        }

    @Test
    fun `the site is searched for the request, not for the answer to a question back`() = runTest(testDispatcher) {
        val history = FakeChatHistoryStore()
        val request = "hoe open ik een winkel?"

        history.save(
            VAULT,
            Conversation(
                listOf(
                    ChatTurn(
                        request,
                        ChatScope.VAULT,
                        TurnOutcome.ANSWERED,
                        "Notities of web?",
                        emptyList(),
                        null
                    ).copy(asked = TurnAsked(TurnTask(request), listOf("notities", "web")))
                )
            )
        )

        val viewModel = ready(chatViewModel(engine, history = history, sourceSites = sites))
        val answered = ask(viewModel, "web")
        send(viewModel, ChatIntent.OnSiteSearch(answered.id))

        assertEquals(listOf("$request\nweb"), sites.asked)
    }

    @Test
    fun `an answer from the site's pages is not judged as the not found before it was`() = runTest(testDispatcher) {
        val viewModel = ready(chatViewModel(engine, sourceSites = sites))
        val id = ask(viewModel, "how do I open a store?").id

        send(viewModel, ChatIntent.OnFeedback(id, false))
        val judged = last(viewModel).feedback
        send(viewModel, ChatIntent.OnSiteSearch(id))
        send(viewModel, ChatIntent.OnSiteClip(id))

        assertEquals(listOf(false, null), listOf(judged?.isGood, last(viewModel).feedback))
    }

    @Test
    fun `a suggested question clicked while a turn is answering starts no second turn`() = runTest(testDispatcher) {
        val viewModel = ready(chatViewModel(engine))
        send(viewModel, ChatIntent.OnQuestionChange("how do I open a store?"))
        viewModel.onIntent(ChatIntent.OnSend)
        val answering = viewModel.state.value.entries
            .last()
            .id

        viewModel.onIntent(ChatIntent.OnFollowUp(answering, "Tell me more"))

        val during = viewModel.state.value.entries.size
        advanceUntilIdle()
        send(viewModel, ChatIntent.OnFollowUp(answering, "Tell me more"))

        assertEquals(listOf(1, 2), listOf(during, viewModel.state.value.entries.size))
    }

    @Test
    fun `a clip of an older turn clicked while a turn is answering clips nothing`() = runTest(testDispatcher) {
        val viewModel = withSites()
        val older = ask(viewModel, "how do I open a store?").id
        send(viewModel, ChatIntent.OnSiteSearch(older))
        send(viewModel, ChatIntent.OnQuestionChange("how do I take payments?"))
        viewModel.onIntent(ChatIntent.OnSend)
        viewModel.onIntent(ChatIntent.OnSiteClip(older))
        advanceUntilIdle()
        assertEquals(emptyList<String>(), sites.clipped)
    }

    @Test
    fun `a clip answer that is stopped stays stopped`() = runTest(testDispatcher) {
        val viewModel = withSites()

        val id = ask(viewModel, "how do I open a store?").id
        send(viewModel, ChatIntent.OnSiteSearch(id))

        sites.held = CompletableDeferred()
        viewModel.onIntent(ChatIntent.OnSiteClip(id))
        runCurrent()
        send(viewModel, ChatIntent.OnStop)

        assertEquals(TurnOutcome.STOPPED, last(viewModel).outcome)
    }

    @Test
    fun `Stop ends a clip of an older turn, which then clips nothing`() = runTest(testDispatcher) {
        val viewModel = withSites()
        val older = clipping(viewModel)

        send(viewModel, ChatIntent.OnStop)
        sites.held?.complete(Unit)
        advanceUntilIdle()

        val stopped = viewModel.state.value.entries
            .first { it.id == older }

        assertEquals(listOf<Any?>(emptyList<String>(), TurnOutcome.STOPPED), listOf(sites.clipped, stopped.outcome))
    }

    @Test
    fun `Clear ends a clip of an older turn running beside a new question`() = runTest(testDispatcher) {
        val viewModel = withSites()
        clipping(viewModel)
        ask(viewModel, "how do I ship?")
        send(viewModel, ChatIntent.OnClearHistory)
        sites.held?.complete(Unit)
        advanceUntilIdle()
        assertEquals(emptyList<String>(), sites.clipped)
    }

    @Test
    fun `a clip that reaches no page fails, and Retry clips the pages again`() = runTest(testDispatcher) {
        val viewModel = withSites()

        val id = ask(viewModel, "how do I open a store?").id
        send(viewModel, ChatIntent.OnSiteSearch(id))
        sites.isOffline = true
        send(viewModel, ChatIntent.OnSiteClip(id))
        val failed = last(viewModel)
        sites.isOffline = false
        send(viewModel, ChatIntent.OnRetry(id))
        val answered = last(viewModel)

        assertEquals(
            listOf<Any?>(
                TurnOutcome.FAILED,
                TurnOutcome.ANSWERED,
                pages.map { it.url }
            ),
            listOf(failed.outcome, answered.outcome, sites.clipped)
        )
    }

    private fun TestScope.clipping(viewModel: ChatViewModel): Long {
        val older = ask(viewModel, "how do I open a store?").id
        send(viewModel, ChatIntent.OnSiteSearch(older))
        ask(viewModel, "how do I take payments?")
        sites.held = CompletableDeferred()
        viewModel.onIntent(ChatIntent.OnSiteClip(older))
        runCurrent()
        return older
    }

    private fun TestScope.withSites(): ChatViewModel = ready(chatViewModel(engine, sourceSites = sites))

    @Test
    fun `a site that could not be looked in says why, and is looked in again`() = runTest(testDispatcher) {
        val viewModel = withSites()
        val id = ask(viewModel, "how do I open a store?").id

        sites.problem = PageProblem.OFFLINE
        send(viewModel, ChatIntent.OnSiteSearch(id))
        val offline = last(viewModel)

        sites.broken = IllegalStateException("no window")
        send(viewModel, ChatIntent.OnSiteSearch(id))
        val broken = last(viewModel)

        sites.problem = null
        sites.broken = null
        send(viewModel, ChatIntent.OnSiteSearch(id))
        val found = last(viewModel)

        assertEquals(
            listOf<Any?>(
                Triple(PageProblem.OFFLINE, false, null),
                Triple(null, true, null),
                Triple(null, false, pages)
            ),
            listOf(offline, broken, found).map { Triple(it.siteProblem, it.isSiteSearchBroken, it.sitePages) }
        )

        assertEquals(listOf(false, false, false), listOf(offline, broken, found).map { it.isLookingInSites })
    }

    @Test
    fun `a search of the site that is stopped ends, and lists nothing`() = runTest(testDispatcher) {
        val viewModel = withSites()
        val id = ask(viewModel, "how do I open a store?").id
        sites.searching = CompletableDeferred()
        viewModel.onIntent(ChatIntent.OnSiteSearch(id))
        runCurrent()
        val looking = last(viewModel).isLookingInSites

        send(viewModel, ChatIntent.OnSiteSearchStop(id))
        sites.searching?.complete(Unit)
        advanceUntilIdle()

        assertEquals(
            listOf<Any?>(true, false, null, null),
            listOf(looking, last(viewModel).isLookingInSites, last(viewModel).sitePages, last(viewModel).siteProblem)
        )
    }

    @Test
    fun `Stop on a later answer leaves the search of a site going, and Clear ends it`() = runTest(testDispatcher) {
        val ended = listOf(ChatIntent.OnStop, ChatIntent.OnClearHistory).map { end ->
            val viewModel = withSites()
            val older = ask(viewModel, "how do I open a store?").id
            sites.searching = CompletableDeferred()
            viewModel.onIntent(ChatIntent.OnSiteSearch(older))
            runCurrent()

            viewModel.onIntent(ChatIntent.OnQuestionChange("how do I ship?"))
            viewModel.onIntent(ChatIntent.OnSend)
            viewModel.onIntent(end)
            val isStopped = viewModel.state.value.entries
                .none { it.isAnswering }

            sites.finished = 0
            sites.searching?.complete(Unit)
            advanceUntilIdle()
            isStopped to sites.finished
        }

        assertEquals(listOf(true to 1, true to 0), ended)
    }

    @Test
    fun `a private person not found offers no site`() = runTest(testDispatcher) {
        engine.reply = { messages ->
            val asked = messages.first().text

            val isPersonAsked = asked.startsWith("You say whether a request asks to find out about a private")

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("ask")
                ReadingReply.ASKED in asked -> ReadingReply.of(web = "buscala en google")
                isPersonAsked -> """{"person":"yes"}"""
                asked.startsWith(LOOP_PROMPT) -> """{"tool":"answer","text":"NOT_FOUND"}"""
                else -> "NOT_FOUND"
            }
        }

        val viewModel = ready(chatViewModel(engine, sourceSites = sites))
        val entry = ask(viewModel, "se llama Marta Ruiz, buscala en google")

        assertEquals(
            listOf<Any?>(TurnOutcome.NOT_FOUND, true, emptyList<String>()),
            listOf(entry.outcome, entry.isPersonWithheld, entry.sites)
        )
    }
}
