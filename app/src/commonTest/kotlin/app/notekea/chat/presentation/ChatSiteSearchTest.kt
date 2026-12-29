package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.conversation.Conversation
import app.notekea.chat.domain.conversation.TurnAsked
import app.notekea.chat.domain.sources.FakeSourceSites
import app.notekea.chat.domain.sources.SourcePage
import app.notekea.chat.domain.turn.ReadingReply
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.NoteFixtures.VAULT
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

/** A question the notes do not answer is offered the site of the vault's web sources; only ticked pages are clipped. */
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

            // The loop finds nothing in the notes; the answer from the pages clipped is written from them.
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

            send(
                viewModel,
                ChatIntent.OnSitePageToggle(
                    id,
                    pages.last().url
                )
            )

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

    // The review of 2026-12-28: after a question back, the site was searched for the answer to it ("web").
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

    // Review of the thumbs: a not found judged bad, then answered from the site's pages, kept the thumbs down.
    @Test
    fun `an answer from the site's pages is not judged as the not found before it was`() = runTest(testDispatcher) {
        val viewModel = ready(chatViewModel(engine, sourceSites = sites))
        val id = ask(viewModel, "how do I open a store?").id

        send(viewModel, ChatIntent.OnFeedback(id, false))
        val judged = last(viewModel).feedback
        send(viewModel, ChatIntent.OnSiteSearch(id))
        send(viewModel, ChatIntent.OnSiteClip(id))

        assertEquals(
            listOf(false, null),
            listOf(judged?.isGood, last(viewModel).feedback)
        )
    }

    // The code review of 2026-11-13: a suggestion or a question's button clicked mid-answer ran two turns at once.
    @Test
    fun `a suggested question clicked while a turn is answering starts no second turn`() = runTest(testDispatcher) {
        val viewModel = ready(chatViewModel(engine))
        send(viewModel, ChatIntent.OnQuestionChange("how do I open a store?"))
        viewModel.onIntent(ChatIntent.OnSend)
        val answering = viewModel.state.value.entries
            .last()
            .id

        viewModel.onIntent(
            ChatIntent.OnFollowUp(answering, "Tell me more")
        )

        val during = viewModel.state.value.entries.size
        advanceUntilIdle()
        send(viewModel, ChatIntent.OnFollowUp(answering, "Tell me more"))

        assertEquals(
            listOf(1, 2),
            listOf(during, viewModel.state.value.entries.size)
        )
    }

    // The code review of 2026-11-22: a clip of an older turn clicked while the newest answered ran beside it, and
    // took the place of the work Stop ends.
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

    // The code review of 2026-11-22: a clip answer stopped was written as ended again when its work was cancelled.
    @Test
    fun `a clip answer that is stopped stays stopped`() = runTest(testDispatcher) {
        val viewModel = withSites()

        val id = ask(viewModel, "how do I open a store?").id
        send(viewModel, ChatIntent.OnSiteSearch(id))

        sites.held = CompletableDeferred()
        viewModel.onIntent(ChatIntent.OnSiteClip(id))
        runCurrent()
        send(viewModel, ChatIntent.OnStop)

        assertEquals(
            TurnOutcome.STOPPED,
            last(viewModel).outcome
        )
    }

    // The code review of 2026-12-01: a clip of an older turn was not among the work Stop ends.
    @Test
    fun `Stop ends a clip of an older turn, which then clips nothing`() = runTest(testDispatcher) {
        val viewModel = withSites()
        val older = clipping(viewModel)

        send(viewModel, ChatIntent.OnStop)
        sites.held?.complete(Unit)
        advanceUntilIdle()

        val stopped = viewModel.state.value.entries
            .first { it.id == older }

        assertEquals(
            listOf<Any?>(emptyList<String>(), TurnOutcome.STOPPED),
            listOf(sites.clipped, stopped.outcome)
        )
    }

    // The code review of 2026-12-01: a new question took the place of a clip's work, which Clear then missed, and
    // the clip wrote to the vault after the chat was cleared.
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

    // The code review of 2026-12-01: a clip that reached no page ended as not found, with no error and no retry.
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

    // An older turn not found, its pages listed and being clipped (held), while a newer turn has ended.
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

    // Review, 2026-12-12 (holdout web 6): a turn whose web was a private person's offers no site to search for them.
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
