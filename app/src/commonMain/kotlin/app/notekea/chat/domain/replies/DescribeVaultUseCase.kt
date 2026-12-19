package app.notekea.chat.domain.replies

import app.notekea.chat.domain.answer.AnswerStep
import app.notekea.chat.domain.answer.VaultAskReader
import app.notekea.chat.domain.answer.streamedReply
import app.notekea.chat.domain.context.ModelProfile
import app.notekea.chat.domain.language.inLanguage
import app.notekea.chat.domain.prompt.OverviewKind
import app.notekea.chat.domain.prompt.OverviewPrompt
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/**
 * What the person asks of the whole vault, in the question's language: what it holds or how its folders could be, told
 * from its map ([OverviewPrompt]), or how it could be better, told from what the app finds in it ([VaultFindings]).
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
        val ask = VaultAskReader(llmEngine = llmEngine).askOf(question = question, notes = notes)

        val told = notes.filter { note ->
            ask.folder == null || ask.folder in note.folders
        }

        // What the app finds goes only to a vault asked how it could be better, and the notes' words to all else.
        val isMended = OverviewKind.BETTER in ask.kinds
        val isMapped = ask.kinds != listOf(OverviewKind.BETTER)
        val found = if (isMended) foundIn(vaultPath = vaultPath, notes = notes) else emptyList()
        val texts = if (isMapped) textsOf(vaultPath = vaultPath, notes = told) else emptyMap()

        val messages = OverviewPrompt
            .messages(
                question = question,
                kinds = ask.kinds,
                notes = told,
                texts = texts,
                found = found
            )
            .inLanguage(language = language)

        // Room for what it is given told again: an overview giving each note's first words was cut short at 600 tokens,
        // in the middle of its recipes (held-out 12, batch 18p). Never past the context less the prompt itself, even
        // below the usual room: it was held to that room at least, past the context (the review of 2026-12-19, L6).
        val givenTokens = messages.first().text.length / CHARS_PER_TOKEN
        val prompt = messages.joinToString(separator = "\n") { it.text }
        val context = ModelProfile.of(llmEngine = llmEngine).contextTokens
        val room = (context - llmEngine.countTokens(text = prompt)).coerceAtLeast(minimumValue = 1)

        val options = GenerationOptions(
            maxTokens = (MAX_TOKENS + givenTokens).coerceAtMost(maximumValue = room),
            temperature = 0f
        )

        // Only a layout sends notes anywhere, and none of its lines sends one where it is.
        val isLayout = ask.kinds.any {
            it == OverviewKind.FOLDERS || it == OverviewKind.ONE_FOLDER
        }

        val kept: (String) -> String = if (isLayout) {
            LayoutLines(notes = notes)::kept
        } else {
            { text -> text }
        }

        emitAll(
            streamedReply(
                llmEngine = llmEngine,
                messages = messages,
                options = options,
                kept = kept
            )
        )
    }

    // "resúmeme todo el vault" was told from the names alone, "they seem to be recipes" (fresh 19, 2026-12-13).
    private suspend fun textsOf(
        vaultPath: String,
        notes: Collection<NoteEntry>
    ): Map<RelativePath, String> {
        val said = OverviewPrompt.saidNotes(notes = notes)
        if (said.size > OverviewPrompt.MOST_SAID) return emptyMap()

        return noteTextCache
            .textsOf(vaultPath = vaultPath, notes = said)
            .mapValues { it.value.body }
    }

    private suspend fun foundIn(vaultPath: String, notes: Collection<NoteEntry>): List<String> {
        if (notes.size > VaultFindings.MOST_NOTES) return emptyList()
        val texts = noteTextCache.textsOf(vaultPath = vaultPath, notes = notes)
        return vaultFindings.of(vaultPath = vaultPath, notes = notes, texts = texts)
    }

    private companion object {
        const val MAX_TOKENS = 600
        const val CHARS_PER_TOKEN = 4
    }
}
