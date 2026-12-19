package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.NoteFileName
import app.notekea.chat.domain.prompt.TextNotesPrompt
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ReplyText

/**
 * A pasted text turned into linked notes (`notes_from_text`): the model writes them a part of the text at a time,
 * and the code writes the index, the folder's note, that links them.
 */
internal class TextNotesComposer(
    private val llmEngine: LlmEngine,
    private val notesReader: TextNotesReader
) {
    /** The notes [step] makes of the text [request] pastes, under the index named after its folder. */
    suspend fun of(step: ActionStep, request: String): List<NoteDraft> {
        val noFolder = ActionProblem.Missing(step.kind, ActionField.FOLDER)
        val folder = step.folder ?: throw ComposeProblem(noFolder)

        val parts = TextParts.of(text = request)

        if (parts.size > MAX_PARTS) {
            throw ComposeProblem(ActionProblem.TextTooLong(request.split(WHITESPACE).size))
        }

        val made = mutableListOf<Pair<String, String>>()

        parts.forEach { part ->
            val json = written(
                messages = TextNotesPrompt.messages(
                    request = request,
                    part = part,
                    usedTitles = made.map { it.first }
                ),
                maxTokens = PART_TOKENS,
                jsonSchema = TextNotesPrompt.SCHEMA
            )

            made += notesReader.readNotes(json = json).orEmpty()
        }

        if (made.isEmpty()) throw ComposeProblem(ActionProblem.Missing(step.kind, ActionField.TEXT))

        val titled = made
            .map { (title, text) ->
                NoteFileName.of(title = title) to text
            }
            .distinctBy { it.first.lowercase() }
            .take(n = MAX_TEXT_NOTES)

        // The index is the folder's note: a part titled as the folder is its own text, not a second note in its place.
        val (own, notes) = titled.partition {
            it.first.equals(other = folder.name, ignoreCase = true)
        }

        val ownText = own.firstOrNull()?.let { "${it.second}\n" }
        val links = notes.joinToString(separator = "") { "- [[${it.first}]]\n" }.ifEmpty { null }
        val heading = "# ${folder.name}\n"
        val index = listOfNotNull(heading, ownText, links).joinToString(separator = "\n")

        return listOf(
            NoteDraft(
                path = folder.child(name = folder.name + MARKDOWN),
                text = index
            )
        ) +
            notes.map { (title, text) ->
                NoteDraft(
                    path = folder.child(name = title + MARKDOWN),
                    text = "# $title\n\n$text\n"
                )
            }
    }

    private suspend fun written(
        messages: List<ChatMessage>,
        maxTokens: Int,
        jsonSchema: String
    ): String {
        val text = ReplyText.of(
            llmEngine = llmEngine,
            messages = messages,
            options = GenerationOptions(
                maxTokens = maxTokens,
                temperature = TEMPERATURE,
                jsonSchema = jsonSchema
            )
        )

        return text.trim()
    }

    private companion object {
        const val MARKDOWN = ".md"
        const val TEMPERATURE = 0.3f
        const val PART_TOKENS = 1_400
        const val MAX_PARTS = 5
        const val MAX_TEXT_NOTES = 15
        val WHITESPACE = Regex(pattern = "\\s+")
    }
}
