package app.notekea.feature.chat.domain.prompt

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

internal object ExamplesPrompt {
    fun of(
        system: String,
        examples: List<Pair<String, String>>,
        said: String
    ): List<ChatMessage> {
        val shown = examples.flatMap { (request, reply) ->
            listOf(askedOf(request), ChatMessage(ChatRole.ASSISTANT, reply))
        }

        return listOf(ChatMessage(ChatRole.SYSTEM, system)) + shown + askedOf(said)
    }

    private fun askedOf(said: String) = ChatMessage(ChatRole.USER, "Request: $said")
}
