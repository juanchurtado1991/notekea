package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.turn.ReadingReply
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The app's lines of a reply are in the reply's language; a question too short to tell takes the chat's. */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatReplyLanguageTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine().apply {
        reply = { messages ->
            val asked = messages.first().text
            val said = messages.last().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("talk")
                !asked.startsWith(ReadingReply.ASKED) -> ANSWER
                WEB_LEAD in said -> ReadingReply.of(language = "English")
                "inglés" in said -> ReadingReply.of(language = "English")
                "recetas" in said -> ReadingReply.of(language = "Spanish")
                else -> ReadingReply.of()
            }
        }
    }

    private fun TestScope.languagesOf(vararg questions: String): List<ReplyLanguage?> {
        val viewModel = ready(chatViewModel(engine), emptyList())
        questions.forEach { ask(viewModel, it) }

        return viewModel.state.value.entries
            .map { it.language }
    }

    @Test
    fun `a question too short to tell its language is replied to in the chat's`() = runTest(testDispatcher) {
        assertEquals(
            listOf<ReplyLanguage?>(ReplyLanguage.SPANISH, ReplyLanguage.SPANISH),
            languagesOf(SPANISH_QUESTION, "ok")
        )
    }

    @Test
    fun `a language asked for by name is the reply's, and none told is the app's`() = runTest(testDispatcher) {
        assertEquals(
            listOf(null, ReplyLanguage.SPANISH, ReplyLanguage.ENGLISH),
            languagesOf("ok", SPANISH_QUESTION, "contéstame en inglés")
        )
    }

    @Test
    fun `talk is written in the language its request was read in`() = runTest(testDispatcher) {
        languagesOf(SPANISH_QUESTION, "ok")

        val talk = engine.generated
            .last { it.last().text.startsWith("ok") }
            .last()
            .text

        assertEquals(true, "Write your reply in Spanish" in talk)
    }

    @Test
    fun `a button that words its task in English is replied to in the chat's language`() = runTest(testDispatcher) {
        val viewModel = ready(chatViewModel(engine), emptyList())
        val asked = ask(viewModel, SPANISH_QUESTION)
        send(viewModel, ChatIntent.OnWebSearch(asked.id, "Buscar en la web"))

        val entry = viewModel.state.value.entries
            .last()

        assertEquals(
            listOf("$WEB_LEAD$SPANISH_QUESTION", ReplyLanguage.SPANISH),
            listOf(entry.task.said, entry.language)
        )
    }

    @Test
    fun `a chat reopened goes on in its language`() = runTest(testDispatcher) {
        val turn = ChatTurn(
            SPANISH_QUESTION,
            ChatScope.VAULT,
            TurnOutcome.ANSWERED,
            emptyList(),
            null,
            language = "Spanish"
        )

        val history = FakeChatHistoryStore().apply { turns[VAULT] = listOf(turn) }
        val viewModel = ready(chatViewModel(engine, history = history), emptyList())

        assertEquals(ReplyLanguage.SPANISH, ask(viewModel, "ok").language)
    }

    private companion object {
        const val SPANISH_QUESTION = "¿qué recetas tengo para la cena de esta noche?"
        const val WEB_LEAD = "Search the web: "
        const val ANSWER = "Tienes la receta de arepas."
    }
}
