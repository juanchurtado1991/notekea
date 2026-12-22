package app.notekea.chat.domain.replies

import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.ChatExchange
import app.notekea.chat.domain.answer.Answer
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.answer.AnswerStep
import app.notekea.chat.domain.language.inLanguage
import app.notekea.chat.domain.prompt.ConversePrompt
import app.notekea.chat.domain.writing.AttachedTexts
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * The chat talking, not answering from the notes: a greeting, thanks, an opinion or advice, with the chat so far
 * ([ConversePrompt]). About a [note], it reads the note first and shows it as the one source.
 */
class ConverseUseCase(
    private val llmEngine: LlmEngine,
    private val noteTextCache: NoteTextCache
) {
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
        // With the documents it attaches: talk about a note that holds a pasted PDF is about the PDF's text.
        val body = note
            ?.let { attachedTexts.of(vaultPath, it, notes).text }
            .orEmpty()

        val source = note?.let {
            AnswerSource(
                1,
                it.file.path,
                emptyList(),
                0 until body.length.coerceAtMost(SNIPPET_CHARS),
                body.take(SNIPPET_CHARS)
            )
        }

        val read = listOfNotNull(source)
        val written = StringBuilder()

        try {
            llmEngine
                .generate(
                    messages = ConversePrompt
                        .messages(
                            message = message,
                            history = history,
                            note = note?.let {
                                it.file.path.nameWithoutExtension to body
                            },
                            today = today,
                            working = working
                        ).inLanguage(language),
                    options = GenerationOptions(MAX_TOKENS, TEMPERATURE)
                ).collect { piece ->
                    written.append(piece)

                    emit(
                        AnswerStep.Writing(
                            written.toString().trim(),
                            read
                        )
                    )
                }
        } catch (exception: LlmException) {
            return@flow emit(AnswerStep.Failed(ChatError.Model(exception.error)))
        }

        emit(
            AnswerStep.Done(
                Answer(
                    written.toString().trim(),
                    read,
                    read
                )
            )
        )
    }

    private companion object {
        const val MAX_TOKENS = 450
        const val TEMPERATURE = 0.6f
        const val SNIPPET_CHARS = 300
    }
}
