package app.notekea.chat.domain.model

import app.notekea.chat.domain.prompt.ExamplesPrompt
import app.notekea.core.llm.domain.ChatMessage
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
    private val read = mutableMapOf<Pair<WordsQuestion, String>, Map<String, String?>?>()

    override suspend fun of(question: WordsQuestion, text: String): Map<String, String?>? {
        val asked = question to text
        if (asked !in read) read[asked] = readOf(question, text)
        return read[asked]
    }

    private suspend fun readOf(question: WordsQuestion, text: String): Map<String, String?>? {
        val fields = ModelQuestion.fieldsOf(
            llmEngine,
            modelJson,
            messagesOf(question, text),
            question.fields.size * FIELD_TOKENS,
            question.schema
        ) ?: return null

        return question.fields.associate { (name, _) ->
            name to CopiedWords.of(
                fields[name].orEmpty(),
                text,
                CopiedWords.Copy.AS_WRITTEN
            )
        }
    }

    private fun messagesOf(question: WordsQuestion, text: String): List<ChatMessage> =
        ExamplesPrompt.of(question.system, question.examples, text)

    private companion object {
        const val FIELD_TOKENS = 80
    }
}
