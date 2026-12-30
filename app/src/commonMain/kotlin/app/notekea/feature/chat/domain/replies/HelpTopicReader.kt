package app.notekea.feature.chat.domain.replies

import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.model.fieldsOf
import app.notekea.feature.chat.domain.prompt.HelpTopicPrompt

internal class HelpTopicReader(private val llmEngine: LlmEngine, private val modelJson: ModelJson) {
    suspend fun topicsOf(question: String, guide: HelpGuide): List<HelpTopic>? {
        if (guide.topics.isEmpty()) return emptyList()

        val reply = ModelQuestion.fieldsOf(
            llmEngine,
            modelJson,
            HelpTopicPrompt.messagesOf(question, guide.topics),
            MAX_TOKENS,
            HelpTopicPrompt.schemaOf(guide.topics.size)
        )

        return reply?.let { HelpTopicPrompt.of(it, guide.topics) }
    }

    private companion object {
        const val MAX_TOKENS = 48
    }
}
