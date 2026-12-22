package app.notekea.chat.presentation

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The app's lines of a reply are in the language the reply is written in (the code review of 2026-12-01): a question
 * too short to tell its language takes the chat's, as the model's reply does.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatReplyLanguageTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()

    @Test
    fun `a question too short to tell its language is replied to in the chat's`() = runTest(testDispatcher) {
        engine.reply = { ANSWER }

        val viewModel = chatViewModel(
            engine,
            FakeNoteContentStore(),
            FakeVectorIndex(),
            FakeTextEmbedder(),
            FakeActionRunner(),
            FakeChatHistoryStore(),
            FakeTextClipboard()
        )

        viewModel.onIntent(ChatIntent.OnNotesChange(emptyList()))
        viewModel.onIntent(ChatIntent.OnIndexChange(true))
        advanceUntilIdle()
        asked(viewModel, SPANISH_QUESTION)
        asked(viewModel, "ok")

        assertEquals(
            listOf(ReplyLanguage.SPANISH, ReplyLanguage.SPANISH),
            viewModel.state.value.entries
                .map { it.language }
        )
    }

    private fun TestScope.asked(viewModel: ChatViewModel, question: String) {
        viewModel.onIntent(ChatIntent.OnQuestionChange(question))
        viewModel.onIntent(ChatIntent.OnSend)
        advanceUntilIdle()
    }

    private companion object {
        const val SPANISH_QUESTION = "¿qué recetas tengo para la cena de esta noche?"
        const val ANSWER = "Tienes la receta de arepas."
    }
}
