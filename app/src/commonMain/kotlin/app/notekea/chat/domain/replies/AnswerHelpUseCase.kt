package app.notekea.chat.domain.replies

import app.notekea.chat.domain.ChatExchange
import app.notekea.chat.domain.answer.AnswerStep
import app.notekea.chat.domain.answer.streamedReply
import app.notekea.chat.domain.language.inLanguage
import app.notekea.chat.domain.prompt.HelpPrompt
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/**
 * "How do I…" and "what can you do", answered from the app's guide ([HelpGuideSource]) with the person's shortcuts,
 * never by acting: the topics are found from the [question] and the plan's [request] (the question as it stands
 * alone), the first topic's request to try is offered, and the model explains in the question's language.
 */
class AnswerHelpUseCase(
    private val llmEngine: LlmEngine,
    private val guideSource: HelpGuideSource
) {
    operator fun invoke(
        question: String,
        request: String,
        history: List<ChatExchange>,
        shortcuts: Map<String, String>,
        language: String? = null
    ): Flow<AnswerStep> = flow {
        val guide = guideSource.load()

        val found = (
            guide.about(question = "$question $request").ifEmpty { guide.topics.take(1) }
        ).map {
            it.copy(
                text = HelpGuide.filled(it.text, shortcuts)
            )
        }

        found
            .firstNotNullOfOrNull { it.tryRequest }
            ?.let { emit(AnswerStep.Offered(it)) }

        emitAll(
            streamedReply(
                llmEngine,
                HelpPrompt
                    .messages(question = question, topics = found, history = history)
                    .inLanguage(language),
                GenerationOptions(MAX_TOKENS, 0f)
            )
        )
    }

    private companion object {
        const val MAX_TOKENS = 350
    }
}
