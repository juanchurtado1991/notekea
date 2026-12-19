package app.notekea.chat.domain.sources

import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.answer.AnswerStep
import app.notekea.chat.domain.prompt.FoundAnswerPrompt
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * The answer to a question from pages clipped a moment ago for it, the text so far at each step ([AnswerStep.Writing]):
 * written from their text and nothing else, since the notes' index has not read them yet. A failing model ends it
 * [AnswerStep.Failed], never as pages that do not say (the review of 2026-12-19, L5).
 */
class AnswerFromPagesUseCase(private val llmEngine: LlmEngine) {
    operator fun invoke(question: String, pages: List<ClippedPage>): Flow<AnswerStep> = flow {
        val found =
            pages.map { "Note ${it.path.nameWithoutExtension}:\n${it.text.take(n = PAGE_CHARS)}" }

        val text = StringBuilder()

        try {
            llmEngine
                .generate(
                    messages = FoundAnswerPrompt.answer(task = question, found = found),
                    options = GenerationOptions(maxTokens = ANSWER_TOKENS, temperature = 0f)
                )
                .collect {
                    text.append(it)

                    emit(
                        value = AnswerStep.Writing(
                            text = text.toString(),
                            read = emptyList()
                        )
                    )
                }
        } catch (exception: LlmException) {
            emit(value = AnswerStep.Failed(error = ChatError.Model(error = exception.error)))
        }
    }

    private companion object {
        const val PAGE_CHARS = 4_000
        const val ANSWER_TOKENS = 800
    }
}
