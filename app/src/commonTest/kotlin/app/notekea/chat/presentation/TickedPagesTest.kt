package app.notekea.chat.presentation

import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.TurnWeb
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.web.pagePassagesOf
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.turn.ReadingReply
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.preferences.domain.AppPreferences
import app.notekea.core.preferences.domain.FakeAppPreferencesStore
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.core.web.domain.PageProblem
import app.notekea.core.web.domain.WebResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The pages a person ticked among the sources found: when none can be read the app itself says so and why, and offers
 * the ones left (the second look of 2026-12-28: "I couldn't find this in your notes" was said).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TickedPagesTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()
    private val refusing = mutableMapOf<String, PageProblem>()

    private val tools = listOf(
        WebSearchTool { _, _ -> Outcome.Success(PAGES.map { WebResult("Tomaten", it, "Aussaat im März.") }) },
        FetchTool(
            { url -> refusing[url]?.let { Outcome.Failure(it) } ?: Outcome.Success("Aussaat im März.") },
            pagePassagesOf(engine)
        ),
        AnswerTool()
    )

    // The chat once it found the three sources.
    private fun TestScope.found(): ChatViewModel {
        val calls = ArrayDeque(listOf("""{"tool":"web_search","query":"San-Marzano Aussaat"}"""))

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                ReadingReply.ASKED in asked -> ReadingReply.of(web = "such im Netz")
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("web")
                asked.startsWith(RouteReply.PERSON_ASKED) -> RouteReply.NO_PERSON
                asked.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: """{"tool":"answer","text":"Im März."}"""
                else -> "Im März."
            }
        }

        val asking = FakeAppPreferencesStore(AppPreferences(asksBeforePages = true))
        val toolsets = Toolsets(mapOf(WorkKind.WEB to tools))
        val chat = ready(chatViewModel(engine, toolsets = toolsets, preferences = asking))
        ask(chat, "such im Netz San-Marzano Aussaat")
        return chat
    }

    private fun TestScope.read(chat: ChatViewModel, vararg pages: String): ChatEntry {
        val from = chat.state.value.entries
            .last()
        (from.pickedSources + pages).filterNot { it in from.pickedSources && it in pages }.forEach {
            chat.onIntent(ChatIntent.OnSourceToggle(from.id, it))
        }
        send(chat, ChatIntent.OnSourcesRead(from.id))
        return chat.state.value.entries
            .last()
    }

    private fun ChatEntry.offered() = foundSources.map { it.result.url }

    @Test
    fun `a page ticked that is refused is told with its reason, and the others are offered with none ticked`() =
        runTest(testDispatcher) {
            val chat = found()
            assertEquals(
                PAGES,
                chat.state.value.entries
                    .last()
                    .offered()
            )
            refusing[PAGES[0]] = PageProblem.REFUSED

            val told = read(chat, PAGES[0])

            assertEquals(
                listOf(ActionProblem.PageFailed(PageProblem.REFUSED), "", PAGES.drop(1), emptySet<String>()),
                listOf(told.action?.problem, told.answer, told.offered(), told.pickedSources)
            )

            val answered = read(chat, PAGES[2])

            assertEquals(
                listOf(TurnOutcome.ANSWERED, listOf(PAGES[2]), emptyList<String>()),
                listOf(answered.outcome, answered.pages.map { it.address }, answered.offered())
            )
        }

    @Test
    fun `two pages ticked and one refused still answers from the other`() = runTest(testDispatcher) {
        refusing[PAGES[0]] = PageProblem.ASKS_LATER
        val answered = read(found(), PAGES[0], PAGES[1])

        assertEquals(
            listOf(TurnOutcome.ANSWERED, null, listOf(PAGES[1]), emptyList<String>()),
            listOf(answered.outcome, answered.action, answered.pages.map { it.address }, answered.offered())
        )
    }

    @Test
    fun `two pages ticked and both refused are told as that`() = runTest(testDispatcher) {
        PAGES.take(2).forEach { refusing[it] = PageProblem.TOO_SLOW }
        val told = read(found(), PAGES[0], PAGES[1])

        assertEquals(
            listOf(ActionProblem.PageFailed(PageProblem.TOO_SLOW), PAGES.drop(2)),
            listOf(told.action?.problem, told.offered())
        )
    }

    // With no browser no other page would be read; once there is one the same pages are read, and the rest kept.
    @Test
    fun `with no browser the others are not offered, and are once it is there and the page refuses`() =
        runTest(testDispatcher) {
            val chat = found()
            refusing[PAGES[0]] = PageProblem.NO_BROWSER
            val none = read(chat, PAGES[0])
            refusing[PAGES[0]] = PageProblem.REFUSED
            send(chat, ChatIntent.OnRetry(none.id))

            assertEquals(
                listOf(emptyList(), PAGES.drop(1)),
                listOf(
                    none.offered(),
                    chat.state.value.entries
                        .last()
                        .offered()
                )
            )
        }

    @Test
    fun `a page read when tried again is no longer one that was not`() {
        val web = TurnWeb()
        PAGES.forEach { web.unread(it, PageProblem.TOO_SLOW) }
        assertEquals(PageProblem.TOO_SLOW, web.endOf(PAGES))

        web.keep(ReadPage(PAGES[0], "Aussaat im März."))
        assertEquals(null, web.endOf(PAGES))
    }

    private companion object {
        val PAGES = listOf("https://samen.example/a", "https://garten.example/b", "https://beet.example/c")
    }
}
