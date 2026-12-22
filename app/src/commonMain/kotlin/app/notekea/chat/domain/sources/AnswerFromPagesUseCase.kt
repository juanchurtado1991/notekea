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
 * Answers a question from pages just clipped for it, from their text alone since the index has not read them yet; a
 * failing model ends [AnswerStep.Failed].
 */
class AnswerFromPagesUseCase(private val llmEngine: LlmEngine) {
    operator fun invoke(question: String, pages: List<ClippedPage>): Flow<AnswerStep> = flow {
        val found = pages.map { "Note ${it.path.nameWithoutExtension}:\n${it.text.take(PAGE_CHARS)}" }

        val text = StringBuilder()

        try {
            llmEngine
                .generate(
                    messages = FoundAnswerPrompt.answer(question, found),
                    options = GenerationOptions(ANSWER_TOKENS, 0f)
                ).collect {
                    text.append(it)

                    emit(
                        AnswerStep.Writing(
                            text.toString(),
                            emptyList()
                        )
                    )
                }
        } catch (exception: LlmException) {
            emit(AnswerStep.Failed(ChatError.Model(exception.error)))
        }
    }

    private companion object {
        const val PAGE_CHARS = 4_000
        const val ANSWER_TOKENS = 800
    }
}
