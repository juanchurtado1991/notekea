package app.notekea.feature.chat.domain.answer

import app.notekea.feature.chat.domain.ChatError

sealed interface AnswerStep {
    data class Writing(val text: String, val read: List<AnswerSource>) : AnswerStep

    data class ReadInPart(val names: List<String>) : AnswerStep

    data class Offered(val request: String) : AnswerStep

    data class Done(val answer: Answer) : AnswerStep

    data class Failed(val error: ChatError) : AnswerStep
}
