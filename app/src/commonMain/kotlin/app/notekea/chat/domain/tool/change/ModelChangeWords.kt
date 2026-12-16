package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.tool.ModelJson
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText
import app.notekea.core.notes.domain.TextFolder

/**
 * The words of [task] read by the model in whatever language, and checked to be the person's. Apart from the reading
 * every request gets (`RequestReader`): a field more there had it read the others worse (2026-12-16).
 */
internal class ModelChangeWords(
    private val llmEngine: LlmEngine,
    private val modelJson: ModelJson,
    private val task: String
) : ChangeWords {
    // Asked once a turn: a call made again asks nothing new.
    private val asked = mutableMapOf<String, Map<String, String>>()

    override suspend fun tag(): String = copiedOf(
        words = fieldsOf(messages = ChangeWordsPrompt::tag, schema = ChangeWordsPrompt.TAG_SCHEMA)[
            ChangeWordsPrompt.TAG
        ]
    ).trim().trimStart('#')

    override suspend fun newNote(): NewNoteWords {
        val fields = fieldsOf(
            messages = ChangeWordsPrompt::newNote,
            schema = ChangeWordsPrompt.NOTE_SCHEMA
        )

        return NewNoteWords(
            template = copiedOf(words = fields[ChangeWordsPrompt.TEMPLATE]),
            holds = copiedOf(words = fields[ChangeWordsPrompt.HOLDS])
        )
    }

    private suspend fun fieldsOf(
        messages: (said: String) -> List<ChatMessage>,
        schema: String
    ): Map<String, String> = asked.getOrPut(key = schema) {
        val json = try {
            ReplyText.of(
                llmEngine = llmEngine,
                messages = messages(PastedText.wordsOf(request = task)),
                options = GenerationOptions(
                    maxTokens = MAX_TOKENS,
                    temperature = 0f,
                    jsonSchema = schema
                )
            )
        } catch (_: LlmException) {
            ""
        }

        modelJson.fields(json = json).orEmpty()
    }

    // The words when the person wrote them, accents and case aside.
    private fun copiedOf(words: String?): String {
        val said = TextFolder.fold(text = PastedText.wordsOf(request = task))

        return words
            .orEmpty()
            .takeIf {
                TextFolder.fold(text = it) in said
            }
            .orEmpty()
    }

    private companion object {
        const val MAX_TOKENS = 120
    }
}
