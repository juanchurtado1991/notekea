package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.conversation.Conversation
import app.notekea.chat.domain.conversation.TurnItem
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.turn.ReadingReply
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.core.web.domain.WebResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the chat searched on the web is searched again with no question, also once the chat is opened again. */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchedBeforeTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()
    private val queries = mutableListOf<String>()

    private val tools = listOf(
        WebSearchTool { query, _ ->
            queries += query
            Outcome.Success(listOf(WebResult("Samen", "https://samen.example/tomaten", "Aussaat im März.")))
        },
        AnswerTool()
    )

    @Test
    fun `a request that goes on with a search sends the same words again`() = runTest(testDispatcher) {
        val history = FakeChatHistoryStore()
        val calls = ArrayDeque(listOf("""{"tool":"web_search","query":"$QUERY"}"""))

        history.save(VAULT, Conversation(listOf(SEARCHED)))

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                ReadingReply.ASKED in asked -> ReadingReply.of(web = "such im Netz")
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("ask")
                asked.startsWith(RouteReply.PERSON_ASKED) -> RouteReply.NO_PERSON
                asked.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: """{"tool":"answer","text":"Im März."}"""
                else -> ""
            }
        }

        val toolsets = Toolsets(mapOf(WorkKind.ASK to tools, WorkKind.WEB to tools))
        ask(ready(chatViewModel(engine, history = history, toolsets = toolsets)), "such im Netz mehr davon")

        assertEquals(listOf(QUERY), queries)
    }

    private companion object {
        const val QUERY = "San-Marzano Aussaat"

        val SEARCHED = ChatTurn(
            "such im Netz, wann man San-Marzano-Tomaten aussät",
            ChatScope.VAULT,
            TurnOutcome.ANSWERED,
            listOf(TurnItem.Call(WebSearchTool.NAME, QUERY, false), TurnItem.Text("Im März.", emptyList())),
            null
        )
    }
}
