package app.notekea.chat.domain.answer

import app.notekea.chat.domain.ChatError
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * A reply the model writes from [messages], shown as it comes, with the [sources] it was written from: help, the
 * vault's overview, talk about a note, an answer from clipped pages.
 */
internal fun streamedReply(
    llmEngine: LlmEngine,
    messages: List<ChatMessage>,
    options: GenerationOptions,
    sources: List<AnswerSource> = emptyList(),
    kept: (String) -> String = { it }
): Flow<AnswerStep> = flow {
    val written = StringBuilder()

    try {
        ReplyText.piecesOf(llmEngine, messages, options).collect { piece ->
            written.append(piece)

            emit(
                AnswerStep.Writing(
                    kept(written.toString().trim()),
                    sources
                )
            )
        }
    } catch (exception: LlmException) {
        return@flow emit(AnswerStep.Failed(ChatError.Model(exception.error)))
    }

    emit(
        AnswerStep.Done(
            Answer(
                kept(written.toString().trim()),
                sources
            )
        )
    )
}
