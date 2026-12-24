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

/** Answers "how do I…" and "what can you do" from the app's guide with the person's shortcuts, never by acting. */
class AnswerHelpUseCase(
    private val llmEngine: LlmEngine,
    private val guideSource: HelpGuideSource
) {
    private val topicReader = HelpTopicReader(llmEngine)

    /**
     * [opened] is the title of a topic read whatever the [question] is about, and [read] the topics it was found to be
     * about already, which are not asked for again.
     */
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
        val topics = (open + (topicReader.topicsOf(asked, guide) ?: read).orEmpty()).distinct()

        // Of no topic, or not read: the guide's first is its tour.
        val found = topics.ifEmpty { guide.topics.take(1) }.map {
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
                    .inLanguage(language ?: THE_QUESTIONS),
                GenerationOptions(MAX_TOKENS, 0f)
            )
        )
    }

    private companion object {
        const val MAX_TOKENS = 350

        // The guide is in English: left unsaid, a reply to a question in another language may be too.
        const val THE_QUESTIONS = "the language of the question"
    }
}
