package app.notekea.chat.domain.answer

import app.notekea.chat.domain.language.inLanguage
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.prompt.OverviewPrompt
import app.notekea.chat.domain.tool.change.ChangeMisuse
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.NoteEntry
import kotlinx.coroutines.flow.Flow

/**
 * "What is in my notes?": the vault described from its map ([OverviewPrompt]), in the question's language; the one
 * folder the question names, when it names one, as "a better way to organize Meetings" asks.
 */
class DescribeVaultUseCase(private val llmEngine: LlmEngine) {
    operator fun invoke(
        question: String,
        notes: Collection<NoteEntry>,
        language: String? = null
    ): Flow<AnswerStep> = streamedReply(
        llmEngine = llmEngine,
        messages = OverviewPrompt
            .messages(
                question = question,
                notes = namedOf(question = question, notes = notes)
            )
            .inLanguage(language = language),
        options = GenerationOptions(maxTokens = MAX_TOKENS, temperature = 0f)
    )

    // The notes of the one folder of the vault the question names, by its name; all of them when it names none, or
    // more than one: "sugiéreme una mejor forma de organizar Meetings" was answered for the whole vault (2026-12-10).
    private fun namedOf(question: String, notes: Collection<NoteEntry>): Collection<NoteEntry> {
        val folders = ActionContext.foldersOf(paths = notes.map { it.file.path })

        val named = folders.filter {
            ChangeMisuse.isWritten(
                value = it.substringAfterLast(delimiter = '/'),
                task = question
            )
        }

        val folder = named.singleOrNull() ?: return notes
        return notes.filter { it.file.path.value.startsWith(prefix = "$folder/") }
    }

    private companion object {
        const val MAX_TOKENS = 350
    }
}
