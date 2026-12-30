package app.notekea.feature.chat.domain.answer

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText
import app.notekea.feature.chat.domain.ChatError
import app.notekea.feature.chat.domain.writing.WebLinks
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

internal fun streamedReply(
    llmEngine: LlmEngine,
    messages: List<ChatMessage>,
    options: GenerationOptions,
    sources: List<AnswerSource> = emptyList(),
    kept: (String) -> String = { it }
): Flow<AnswerStep> = flow {
    val written = StringBuilder()
    val links = WebLinks(own = messages.map { it.text })
    val shown = { links.kept(kept(written.toString().trim())).trim() }

    try {
        ReplyText.piecesOf(llmEngine, messages, options).collect { piece ->
            written.append(piece)

            emit(AnswerStep.Writing(shown(), sources))
        }
    } catch (exception: LlmException) {
        return@flow emit(AnswerStep.Failed(ChatError.Model(exception.error)))
    }

    emit(AnswerStep.Done(Answer(shown(), sources)))
}
