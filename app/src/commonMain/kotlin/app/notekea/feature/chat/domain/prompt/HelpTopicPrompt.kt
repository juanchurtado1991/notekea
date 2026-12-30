package app.notekea.feature.chat.domain.prompt

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.feature.chat.domain.replies.HelpTopic

internal object HelpTopicPrompt {
    const val MOST_TOPICS = 3

    private const val TOPICS = "topics"

    private const val ASKED =
        "You find what a person's question is about in the guide of Notekea, a notes app. Reply with JSON. $TOPICS: " +
            "the numbers of the topics that answer it, the closest first and only those that do, $MOST_TOPICS at " +
            "most; 0 alone when it does not ask how to use Notekea or what it can do:"

    private val NUMBER = Regex("\"(\\d+)\"")

    fun messagesOf(question: String, topics: List<HelpTopic>): List<ChatMessage> {
        val numbered = topics
            .mapIndexed { index, topic -> "${index + 1}: ${topic.title}" }
            .joinToString("\n")

        return listOf(
            ChatMessage(ChatRole.SYSTEM, "$ASKED\n0: none of them\n$numbered"),
            ChatMessage(ChatRole.USER, "Question: $question")
        )
    }

    fun schemaOf(count: Int): String {
        val numbers = (0..count).joinToString(",") { "\"$it\"" }

        return "{\"type\":\"object\",\"properties\":{\"$TOPICS\":{\"type\":\"array\",\"items\":{\"enum\":[" +
            "$numbers]},\"minItems\":1,\"maxItems\":$MOST_TOPICS}},\"required\":[\"$TOPICS\"]}"
    }

    fun of(reply: String, topics: List<HelpTopic>): List<HelpTopic>? {
        val numbers = NUMBER
            .findAll(reply)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .toList()

        if (numbers.isEmpty()) return null

        return numbers
            .mapNotNull { topics.getOrNull(it - 1) }
            .distinct()
            .take(MOST_TOPICS)
    }
}
