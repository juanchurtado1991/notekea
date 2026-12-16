package app.notekea.chat.domain.tool.words

import app.notekea.chat.domain.tool.ModelJson
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText
import app.notekea.core.notes.domain.TextFolder

/**
 * The words the model copies, checked to be the text's own. Apart from the reading every request gets
 * (`RequestReader`): a field more there had it read the others worse (2026-12-16). One reader a turn: what it was
 * asked once is remembered.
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
        val json = try {
            ReplyText.of(
                llmEngine = llmEngine,
                messages = messagesOf(question = question, text = text),
                options = GenerationOptions(
                    maxTokens = question.fields.size * FIELD_TOKENS,
                    temperature = 0f,
                    jsonSchema = question.schema
                )
            )
        } catch (_: LlmException) {
            return null
        }

        val fields = modelJson.fields(json = json) ?: return null

        return question.fields.associate { (name, _) ->
            name to copiedOf(
                words = fields[name].orEmpty(),
                text = text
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

    // The words as the text writes them, accents and case aside: folding keeps every letter in its place.
    private fun copiedOf(words: String, text: String): String {
        val wanted = TextFolder.fold(text = words.trim())
        val at = TextFolder.fold(text = text).indexOf(string = wanted)

        return if (at < 0) {
            ""
        } else {
            text.substring(
                startIndex = at,
                endIndex = at + wanted.length
            )
        }
    }

    private companion object {
        const val FIELD_TOKENS = 80
    }
}
