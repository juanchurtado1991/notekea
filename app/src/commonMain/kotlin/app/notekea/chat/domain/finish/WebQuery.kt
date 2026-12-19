package app.notekea.chat.domain.finish

import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText
import app.notekea.core.notes.domain.TextFolder

/**
 * What the web offered under a request the notes lack would be searched for, said on the offer (the developer,
 * 2026-12-14): "crea una nota sobre ranas" searches "ranas", "investiga sobre X" searches "X", and a question its own
 * words. The model says it; only words of the request are taken, so a query it makes up is never shown.
 */
class WebQuery(
    private val llmEngine: LlmEngine,
    private val modelJson: ModelJson
) {
    /** The query [task] asks the web for, in its own words; null when the model's is not made of them. */
    suspend fun of(task: String): String? {
        val said = PastedText.wordsOf(request = task)
        val reply = "{\n  \"$QUERY\": \"${said.take(n = MOST_CHARS)}\"\n}"

        val json = try {
            ReplyText.of(
                llmEngine = llmEngine,
                messages = messagesOf(task = said),
                options = GenerationOptions(
                    maxTokens = llmEngine.countTokens(text = reply) + SPARE_TOKENS,
                    temperature = 0f,
                    jsonSchema = SCHEMA
                )
            )
        } catch (_: LlmException) {
            return null
        }

        val query = modelJson
            .fields(json = json)
            ?.get(QUERY)
            ?.trim()
            .orEmpty()

        val asked = wordsOf(text = said).toSet()
        val isTheirs = query.isNotEmpty() && wordsOf(text = query).all { it in asked }

        return query.takeIf { isTheirs }
    }

    private fun wordsOf(text: String): List<String> = TextFolder
        .fold(text = text)
        .lowercase()
        .split(NOT_WORD)
        .filter { it.isNotEmpty() }

    private fun messagesOf(task: String): List<ChatMessage> = listOf(
        ChatMessage(
            role = ChatRole.SYSTEM,
            text = "You say what a request to a notes app would search the web for. Reply with JSON. query: what " +
                "the person wants to find out, in the request's own words and language, without what it asks " +
                "done with it (write a note, research, look up, search): \"crea una nota sobre las ranas\" is " +
                "\"ranas\", \"investiga sobre la fotosíntesis\" is \"la fotosíntesis\". A question is kept " +
                "whole, as it was asked."
        ),
        ChatMessage(role = ChatRole.USER, text = "Request: $task")
    )

    private companion object {
        const val QUERY = "query"
        const val MOST_CHARS = 120
        const val SPARE_TOKENS = 8
        val NOT_WORD = Regex(pattern = "[^\\p{L}\\p{N}]+")

        val SCHEMA =
            "{\"type\":\"object\",\"properties\":{\"$QUERY\":{\"type\":\"string\",\"maxLength\":$MOST_CHARS}}," +
                "\"required\":[\"$QUERY\"]}"
    }
}
