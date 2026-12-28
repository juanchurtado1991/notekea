package app.notekea.chat.domain.replies

import app.notekea.chat.domain.answer.AnswerStep
import app.notekea.chat.domain.answer.VaultAskReader
import app.notekea.chat.domain.answer.streamedReply
import app.notekea.chat.domain.context.ModelProfile
import app.notekea.chat.domain.language.inLanguage
import app.notekea.chat.domain.prompt.AnswerLinks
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
 * Answers questions about the whole vault: what it holds, from its map, or how it could be better, from
 * [VaultFindings].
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
        val ask = VaultAskReader(llmEngine = llmEngine).askOf(question, notes)

        val told = notes.filter { note ->
            ask.folder == null || ask.folder in note.folders
        }

        // What the app finds goes only to a vault asked how it could be better, and the notes' words to all else.
        val isMended = OverviewKind.BETTER in ask.kinds
        val isMapped = ask.kinds != listOf(OverviewKind.BETTER)
        val found = if (isMended) foundIn(vaultPath, notes) else emptyList()
        val texts = if (isMapped) textsOf(vaultPath, told) else emptyMap()

        val messages = OverviewPrompt
            .messages(
                question = question,
                kinds = ask.kinds,
                notes = told,
                texts = texts,
                found = found
            ).inLanguage(language)

        // Room for what it is given told again: an overview giving each note's first words is cut short at 600 tokens,
        // in the middle of its recipes. Never past the context less the prompt itself, even below the usual room.
        val givenTokens = messages.first().text.length / CHARS_PER_TOKEN
        val prompt = messages.joinToString("\n") { it.text }
        val context = ModelProfile.of(llmEngine).contextTokens
        val room = (context - llmEngine.countTokens(prompt)).coerceAtLeast(1)

        val options = GenerationOptions(
            (MAX_TOKENS + givenTokens).coerceAtMost(room),
            0f
        )

        // Only a layout sends notes anywhere, and none of its lines sends one where it is.
        val isLayout = ask.kinds.any {
            it == OverviewKind.FOLDERS || it == OverviewKind.ONE_FOLDER
        }

        val layout = LayoutLines(notes).takeIf { isLayout }

        // A note is no web address: the only links left are those the map writes.
        val kept = { text: String -> AnswerLinks.kept(layout?.kept(text) ?: text, prompt).let { layout?.kept(text) ?: text } }

        emitAll(
            streamedReply(
                llmEngine,
                messages,
                options,
                kept = kept
            )
        )
    }

    // The notes' first words, so "resúmeme todo el vault" is not told from the names alone, "they seem to be recipes".
    private suspend fun textsOf(
        vaultPath: String,
        notes: Collection<NoteEntry>
    ): Map<RelativePath, String> {
        val said = OverviewPrompt.saidNotes(notes)
        if (said.size > OverviewPrompt.MOST_SAID) return emptyMap()

        return noteTextCache
            .textsOf(vaultPath = vaultPath, notes = said)
            .mapValues { it.value.body }
    }

    private suspend fun foundIn(vaultPath: String, notes: Collection<NoteEntry>): List<String> {
        if (notes.size > VaultFindings.MOST_NOTES) return emptyList()
        val texts = noteTextCache.textsOf(vaultPath, notes)
        return vaultFindings.of(vaultPath, notes, texts)
    }

    private companion object {
        const val MAX_TOKENS = 600
        const val CHARS_PER_TOKEN = 4
    }
}
