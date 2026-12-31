package app.notekea.feature.chat.domain.finish

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ReplyEnd
import app.notekea.core.llm.domain.ReplyText
import app.notekea.feature.chat.domain.prompt.AnswerPrompt
import app.notekea.feature.chat.domain.writing.WholeText
import kotlinx.coroutines.flow.flowOn

/** The texts written for one answer, shown as they come. One with no room left ends where it is whole. */
internal class AnswerStream(
    private val llmEngine: LlmEngine,
    private val room: Int,
    private val onText: suspend (String) -> Unit
) {
    private val cut = mutableSetOf<String>()

    fun isCut(text: String): Boolean = text in cut

    suspend fun show(text: String) = onText(text)

    suspend fun of(messages: List<ChatMessage>): String {
        var isCut = false
        val written = StringBuilder()

        ReplyText
            .piecesOf(llmEngine, messages, GenerationOptions(room, 0f))
            .flowOn(ReplyEnd { isCut = true })
            .collect { piece ->
                written.append(piece)

                // The not-found reply must never be shown while it streams.
                val text = written.toString()
                val isMark = AnswerPrompt.NOT_FOUND.startsWith(text.trim()) || AnswerPrompt.opensNotFound(text)
                if (!isMark) onText(text)
            }

        val text = written.toString()
        if (!isCut) return text

        val whole = WholeText.of(text.trim())
        cut += whole
        onText(whole)
        return whole
    }
}
