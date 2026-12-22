package app.notekea.chat.domain.language

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/**
 * [this] conversation for the model with the person's [language] said at the end of its last message, so the reply
 * is in it even when the notes, or the plan's rewording of the request, are in another; unchanged when unknown.
 */
internal fun List<ChatMessage>.inLanguage(language: String?): List<ChatMessage> {
    val last = indexOfLast { it.role == ChatRole.USER }

    val isKept = language == null || last < 0
    if (isKept) return this

    val said = "Write your reply in $language, every word of it."

    return mapIndexed { index, message ->
        if (index == last) message.copy(text = "${message.text}\n\n$said") else message
    }
}
