package app.notekea.feature.chat.domain.replies

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.answer.AnswerStep
import app.notekea.feature.chat.domain.answer.VaultAskReader
import app.notekea.feature.chat.domain.answer.streamedReply
import app.notekea.feature.chat.domain.context.ModelProfile
import app.notekea.feature.chat.domain.language.inLanguage
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.prompt.OverviewKind
import app.notekea.feature.chat.domain.prompt.OverviewPrompt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class DescribeVaultUseCase(
    private val llmEngine: LlmEngine,
    private val noteTextCache: NoteTextCache,
    private val vaultFindings: VaultFindings,
    private val modelJson: ModelJson
) {
    operator fun invoke(
        question: String,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        language: String? = null
    ): Flow<AnswerStep> = flow {
        val ask = VaultAskReader(llmEngine, modelJson).askOf(question, notes)

        val told = notes.filter { note ->
            ask.folder == null || ask.folder in note.folders
        }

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

        // A longer overview needs room or it is cut mid-list; it never exceeds the context less the prompt.
        val givenTokens = messages.first().text.length / CHARS_PER_TOKEN
        val prompt = messages.joinToString("\n") { it.text }
        val context = ModelProfile.of(llmEngine).contextTokens
        val room = (context - llmEngine.countTokens(prompt)).coerceAtLeast(1)

        val options = GenerationOptions((MAX_TOKENS + givenTokens).coerceAtMost(room), 0f)

        val isLayout = ask.kinds.any {
            it == OverviewKind.FOLDERS || it == OverviewKind.ONE_FOLDER
        }

        val layout = LayoutLines(notes).takeIf { isLayout }

        emitAll(
            streamedReply(
                llmEngine,
                messages,
                options,
                kept = { layout?.kept(it) ?: it }
            )
        )
    }

    private suspend fun textsOf(vaultPath: String, notes: Collection<NoteEntry>): Map<RelativePath, String> {
        val said = OverviewPrompt.saidNotes(notes)
        if (said.size > OverviewPrompt.MOST_SAID) return emptyMap()

        return noteTextCache
            .textsOf(vaultPath = vaultPath, notes = said)
            .mapValues { it.value.body }
    }

    private suspend fun foundIn(vaultPath: String, notes: Collection<NoteEntry>): List<String> {
        val texts = noteTextCache.textsOf(vaultPath, notes)
        return vaultFindings.of(vaultPath, notes, texts)
    }

    private companion object {
        const val MAX_TOKENS = 600
        const val CHARS_PER_TOKEN = 4
    }
}
