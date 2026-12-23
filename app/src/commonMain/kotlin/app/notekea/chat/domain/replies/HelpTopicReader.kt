package app.notekea.chat.domain.replies

import app.notekea.chat.domain.prompt.HelpTopicPrompt
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion

/** Which topics of the app's guide a question is about, read by the model in one short call. */
internal class HelpTopicReader(private val llmEngine: LlmEngine) {
    /** The closest first; none when it is about no topic of [guide], null when the model's reply says nothing. */
    suspend fun topicsOf(question: String, guide: HelpGuide): List<HelpTopic>? {
        if (guide.topics.isEmpty()) return emptyList()

        val reply = ModelQuestion.jsonOf(
            llmEngine,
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
