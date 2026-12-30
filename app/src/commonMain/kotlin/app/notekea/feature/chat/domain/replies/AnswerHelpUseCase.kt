package app.notekea.feature.chat.domain.replies

import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.feature.chat.domain.ChatExchange
import app.notekea.feature.chat.domain.answer.AnswerStep
import app.notekea.feature.chat.domain.answer.streamedReply
import app.notekea.feature.chat.domain.language.inLanguage
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.prompt.HelpPrompt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class AnswerHelpUseCase(
    private val llmEngine: LlmEngine,
    private val guideSource: HelpGuideSource,
    modelJson: ModelJson
) {
    private val topicReader = HelpTopicReader(llmEngine, modelJson)

    operator fun invoke(
        question: String,
        request: String,
        history: List<ChatExchange>,
        shortcuts: Map<String, String>,
        language: String? = null,
        opened: String? = null,
        read: List<HelpTopic>? = null
    ): Flow<AnswerStep> = flow {
        val guide = guideSource.load()
        val asked = listOf(question, request).filter { it.isNotBlank() }.distinct().joinToString("\n")
        val open = guide.topics.filter { it.title == opened }
        val topics = (open + (read ?: topicReader.topicsOf(asked, guide)).orEmpty()).distinct()

        val found = topics.ifEmpty { guide.topics.take(1) }.map {
            it.copy(text = HelpGuide.filled(it.text, shortcuts))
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
