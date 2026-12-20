package app.notekea.chat.domain.model

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion

/**
 * The words the model copies, checked to be the text's own. Apart from the reading every request gets
 * (`RequestReader`): a field more there makes it read the others worse. One reader a turn: what it was asked once
 * is remembered.
 */
internal class ModelWordsReader(
    private val llmEngine: LlmEngine,
    private val modelJson: ModelJson
) : WordsReader {
    private val read = mutableMapOf<Pair<WordsQuestion, String>, Map<String, String>?>()

    override suspend fun of(question: WordsQuestion, text: String): Map<String, String>? {
        val asked = question to text
        if (asked !in read) read[asked] = readOf(question = question, text = text)
        return read[asked]
    }

    private suspend fun readOf(question: WordsQuestion, text: String): Map<String, String>? {
        val fields = ModelQuestion.fieldsOf(
            llmEngine = llmEngine,
            modelJson = modelJson,
            messages = messagesOf(question = question, text = text),
            maxTokens = question.fields.size * FIELD_TOKENS,
            schema = question.schema
        ) ?: return null

        return question.fields.associate { (name, _) ->
            name to CopiedWords.of(
                words = fields[name].orEmpty(),
                text = text,
                copy = CopiedWords.Copy.AS_WRITTEN
            )
        }
    }

    private fun messagesOf(question: WordsQuestion, text: String): List<ChatMessage> {
        val shown = question.examples.flatMap { (request, reply) ->
            listOf(askedOf(text = request), ChatMessage(role = ChatRole.ASSISTANT, text = reply))
        }

        return listOf(
            ChatMessage(role = ChatRole.SYSTEM, text = question.system)
        ) + shown + askedOf(text = text)
    }

    private fun askedOf(text: String) = ChatMessage(role = ChatRole.USER, text = "Request: $text")

    private companion object {
        const val FIELD_TOKENS = 80
    }
}
