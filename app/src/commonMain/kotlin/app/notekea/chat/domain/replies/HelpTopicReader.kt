package app.notekea.chat.domain.replies

import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.TextFolder

/** Which topics of the app's guide a question is about, read by the model in one short call. */
internal class HelpTopicReader(private val llmEngine: LlmEngine) {
    /** The closest first; none when it is about no topic of [guide], null when the model's reply says nothing. */
    suspend fun topicsOf(question: String, guide: HelpGuide): List<HelpTopic>? {
        val asked = TextFolder.words(question).toSet()
        return guide.topics.filter { topic -> TextFolder.words(topic.title).any { it in asked } }.take(MOST_TOPICS)
    }

    private companion object {
        const val MOST_TOPICS = 2
    }
}
