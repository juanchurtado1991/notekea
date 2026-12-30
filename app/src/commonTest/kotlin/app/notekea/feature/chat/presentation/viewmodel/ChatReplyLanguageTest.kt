package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.chat.domain.language.ReplyLanguage
import app.notekea.feature.chat.presentation.ask
import app.notekea.feature.chat.presentation.chatViewModel
import app.notekea.feature.chat.presentation.ready
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ChatReplyLanguageTest : ViewModelTestBase() {
    private val engine = FakeLlmEngine()

    @Test
    fun `a question too short to tell its language is replied to in the chat's`() = runTest(testDispatcher) {
        engine.reply = { ANSWER }

        val viewModel = ready(chatViewModel(engine), emptyList())
        ask(viewModel, SPANISH_QUESTION)
        ask(viewModel, "ok")

        assertEquals(
            listOf(ReplyLanguage.SPANISH, ReplyLanguage.SPANISH),
            viewModel.state.value.entries
                .map { it.language }
        )
    }

    private companion object {
        const val SPANISH_QUESTION = "¿qué recetas tengo para la cena de esta noche?"
        const val ANSWER = "Tienes la receta de arepas."
    }
}
