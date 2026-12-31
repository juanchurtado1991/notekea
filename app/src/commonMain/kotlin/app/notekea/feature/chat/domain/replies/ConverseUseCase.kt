package app.notekea.feature.chat.domain.replies

import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.ChatExchange
import app.notekea.feature.chat.domain.answer.AnswerSource
import app.notekea.feature.chat.domain.answer.AnswerStep
import app.notekea.feature.chat.domain.answer.streamedReply
import app.notekea.feature.chat.domain.language.inLanguage
import app.notekea.feature.chat.domain.prompt.ConversePrompt
import app.notekea.feature.chat.domain.writing.AttachedTexts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class ConverseUseCase(private val llmEngine: LlmEngine, private val noteTextCache: NoteTextCache) {
    private val attachedTexts = AttachedTexts(noteTextCache)

    operator fun invoke(
        message: String,
        history: List<ChatExchange>,
        vaultPath: String,
        note: NoteEntry?,
        language: String? = null,
        today: String? = null,
        working: String? = null,
        notes: Collection<NoteEntry> = emptyList()
    ): Flow<AnswerStep> = flow {
        val body = note
            ?.let { attachedTexts.of(vaultPath, it, notes).text }
            .orEmpty()

        val source = note?.let { sourceOf(it, vaultPath, body.take(SNIPPET_CHARS)) }

        if (note != null && ConversePrompt.isCut(body)) {
            emit(AnswerStep.ReadInPart(listOf(note.file.path.nameWithoutExtension)))
        }

        val again = history.lastOrNull()?.reply?.let { llmEngine.countTokens(it) } ?: 0

        emitAll(
            streamedReply(
                llmEngine,
                ConversePrompt
                    .messages(
                        message = message,
                        history = history,
                        note = note?.let {
                            it.file.path.nameWithoutExtension to body
                        },
                        today = today,
                        working = working
                    ).inLanguage(language),
                GenerationOptions(MAX_TOKENS + again, TEMPERATURE),
                listOfNotNull(source)
            )
        )
    }

    private suspend fun sourceOf(note: NoteEntry, vaultPath: String, snippet: String): AnswerSource {
        val at = noteTextCache.bodyOf(vaultPath, note).orEmpty().indexOf(snippet)

        return AnswerSource(
            1,
            note.file.path,
            emptyList(),
            if (at < 0) IntRange.EMPTY else at until at + snippet.length,
            snippet
        )
    }

    private companion object {
        const val MAX_TOKENS = 450
        const val TEMPERATURE = 0.6f
        const val SNIPPET_CHARS = 300
    }
}
