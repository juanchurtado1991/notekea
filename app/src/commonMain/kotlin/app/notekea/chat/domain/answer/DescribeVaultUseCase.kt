package app.notekea.chat.domain.answer

import app.notekea.chat.domain.context.ModelProfile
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
 * small enough has each note's first words beside its name, so a summary tells what the notes say; what the app
 * finds to mend ([VaultFindings]) goes beside it, for "how could my vault be better?".
 */
class DescribeVaultUseCase(
    private val llmEngine: LlmEngine,
    private val noteTextCache: NoteTextCache,
    private val vaultFindings: VaultFindings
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
        val isFound = notes.size <= VaultFindings.MOST_NOTES

        // One read of the notes for both: the whole vault when what the app finds is told, else the notes said.
        val read = when {
            isFound -> notes
            isSaid -> said
            else -> emptyList()
        }

        val all = noteTextCache.textsOf(vaultPath = vaultPath, notes = read)

        val saidPaths = said
            .takeIf { isSaid }
            .orEmpty()
            .mapTo(destination = HashSet()) { it.file.path }

        val texts = all
            .filterKeys { path ->
                path in saidPaths
            }
            .mapValues { it.value.body }

        val found = if (isFound) {
            vaultFindings.of(vaultPath = vaultPath, notes = notes, texts = all)
        } else {
            emptyList()
        }

        val messages = OverviewPrompt
            .messages(question = question, notes = notes, texts = texts, found = found)
            .inLanguage(language = language)

        // Room for the map told again: an overview giving each note's first words was cut short at 600 tokens, in the
        // middle of its recipes (held-out 12, batch 18p).
        // Never past the slot the prompt leaves: the model's context less the prompt itself.
        val mapTokens = OverviewPrompt.mapOf(notes = notes, texts = texts).length / CHARS_PER_TOKEN
        val prompt = messages.joinToString(separator = "\n") { it.text }
        val context = ModelProfile.of(llmEngine = llmEngine).contextTokens
        val room = context - llmEngine.countTokens(text = prompt)
        val most = room.coerceAtLeast(minimumValue = MAX_TOKENS)

        val options = GenerationOptions(
            maxTokens = (MAX_TOKENS + mapTokens).coerceAtMost(maximumValue = most),
            temperature = 0f
        )

        val layout = LayoutLines(notes = notes)

        val reply = streamedReply(
            llmEngine = llmEngine,
            messages = messages,
            options = options,
            kept = layout::kept
        )

        emitAll(reply)
    }

    private companion object {
        const val MAX_TOKENS = 600
        const val CHARS_PER_TOKEN = 4
    }
}
