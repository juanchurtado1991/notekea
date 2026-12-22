package app.notekea.chat.domain.prompt

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/** A question taught by [examples], each a request and the reply to it, then asked of [said]. */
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
