package app.notekea.chat.domain.answer

import app.notekea.chat.domain.ChatError
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** A reply the model writes from [messages], shown as it comes, citing nothing: help, the vault's overview. */
internal fun streamedReply(
    llmEngine: LlmEngine,
    messages: List<ChatMessage>,
    options: GenerationOptions,
    kept: (String) -> String = { it }
): Flow<AnswerStep> = flow {
    val written = StringBuilder()

    try {
        llmEngine.generate(messages = messages, options = options).collect { piece ->
            written.append(piece)

            emit(
                value = AnswerStep.Writing(
                    text = kept(written.toString().trim()),
                    read = emptyList()
                )
            )
        }
    } catch (exception: LlmException) {
        return@flow emit(AnswerStep.Failed(ChatError.Model(exception.error)))
    }

    emit(
        value = AnswerStep.Done(
            answer = Answer(
                text = kept(written.toString().trim()),
                sources = emptyList(),
                read = emptyList()
            )
        )
    )
}
