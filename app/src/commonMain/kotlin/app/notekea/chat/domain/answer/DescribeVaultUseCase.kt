package app.notekea.chat.domain.answer

import app.notekea.chat.domain.language.inLanguage
import app.notekea.chat.domain.prompt.OverviewPrompt
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/**
 * "What is in my notes?": the vault described from its map ([OverviewPrompt]), in the question's language. A vault
 * small enough has each note's first words beside its name, so a summary tells what the notes say.
 */
class DescribeVaultUseCase(
    private val llmEngine: LlmEngine,
    private val noteTextCache: NoteTextCache
) {
    operator fun invoke(
        question: String,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        language: String? = null
    ): Flow<AnswerStep> = flow {
        // "resúmeme todo el vault" was told from the names alone, "they seem to be recipes" (fresh 19, 2026-12-13).
        val said = OverviewPrompt.saidNotes(notes = notes)
        val isSaid = said.size <= OverviewPrompt.MOST_SAID

        val texts = if (isSaid) {
            noteTextCache
                .textsOf(vaultPath = vaultPath, notes = said)
                .mapValues { it.value.body }
        } else {
            emptyMap()
        }

        val messages = OverviewPrompt
            .messages(question = question, notes = notes, texts = texts)
            .inLanguage(language = language)

        // Room for the map told again: an overview giving each note's first words was cut short at 600 tokens, in the
        // middle of its recipes (held-out 12, batch 18p).
        val mapTokens = OverviewPrompt.mapOf(notes = notes, texts = texts).length / CHARS_PER_TOKEN

        val options = GenerationOptions(
            maxTokens = MAX_TOKENS + mapTokens,
            temperature = 0f
        )

        emitAll(streamedReply(llmEngine = llmEngine, messages = messages, options = options))
    }

    private companion object {
        const val MAX_TOKENS = 600
        const val CHARS_PER_TOKEN = 4
    }
}
