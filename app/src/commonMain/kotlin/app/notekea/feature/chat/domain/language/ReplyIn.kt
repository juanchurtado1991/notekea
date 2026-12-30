package app.notekea.feature.chat.domain.language

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

internal fun List<ChatMessage>.inLanguage(language: String?): List<ChatMessage> {
    val last = indexOfLast { it.role == ChatRole.USER }

    val isKept = language == null || last < 0
    if (isKept) return this

    val said = "Write your reply in $language, every word of it."

    return mapIndexed { index, message ->
        if (index == last) message.copy(text = "${message.text}\n\n$said") else message
    }
}
