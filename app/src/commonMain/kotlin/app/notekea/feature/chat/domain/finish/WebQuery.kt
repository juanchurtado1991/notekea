package app.notekea.feature.chat.domain.finish

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.model.fieldsOf

class WebQuery(private val llmEngine: LlmEngine, private val modelJson: ModelJson) {
    suspend fun of(said: String): String? {
        val reply = "{\n  \"$QUERY\": \"${said.take(MOST_CHARS)}\"\n}"

        val fields = ModelQuestion.fieldsOf(
            llmEngine,
            modelJson,
            messagesOf(said),
            llmEngine.countTokens(text = reply) + SPARE_TOKENS,
            SCHEMA
        )

        val query = fields?.get(QUERY)?.trim().orEmpty()

        val asked = TextFolder.words(said).toSet()
        val isTheirs = query.isNotEmpty() && TextFolder.words(query).all { it in asked }

        return query.takeIf { isTheirs }
    }

    private fun messagesOf(task: String): List<ChatMessage> = listOf(
        ChatMessage(
            ChatRole.SYSTEM,
            "You say what a request to a notes app would search the web for. Reply with JSON. query: what " +
                "the person wants to find out, in the request's own words and language, without what it asks " +
                "done with it (write a note, research, look up, search): \"crea una nota sobre las ranas\" is " +
                "\"ranas\", \"investiga sobre la fotosíntesis\" is \"la fotosíntesis\". A question is kept " +
                "whole, as it was asked."
        ),
        ChatMessage(ChatRole.USER, "Request: $task")
    )

    private companion object {
        const val QUERY = "query"
        const val MOST_CHARS = 120
        const val SPARE_TOKENS = 8

        val SCHEMA =
            "{\"type\":\"object\",\"properties\":{\"$QUERY\":{\"type\":\"string\",\"maxLength\":$MOST_CHARS}}," +
                "\"required\":[\"$QUERY\"]}"
    }
}
