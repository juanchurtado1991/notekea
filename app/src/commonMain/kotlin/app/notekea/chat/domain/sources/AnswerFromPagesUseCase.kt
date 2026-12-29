package app.notekea.chat.domain.sources

import app.notekea.chat.domain.answer.AnswerStep
import app.notekea.chat.domain.answer.streamedReply
import app.notekea.chat.domain.context.ModelProfile
import app.notekea.chat.domain.prompt.FoundAnswerPrompt
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LongText
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/**
 * Answers a question from pages just clipped for it, from their text alone since the index has not read them yet: as
 * much of each as the prompt holds, one cut said to be ([AnswerStep.Cut]). A failing model ends [AnswerStep.Failed].
 */
class AnswerFromPagesUseCase(private val llmEngine: LlmEngine) {
    operator fun invoke(question: String, pages: List<ClippedPage>): Flow<AnswerStep> = flow {
        val room = roomIn(FoundAnswerPrompt.answer(question, pages.map { shown(it, LongText.CUT) }))
        val texts = pages.map { LongText.cut(it.text, room / pages.size.coerceAtLeast(1), llmEngine) }
        val found = pages.zip(texts) { page, text -> shown(page, text) }

        val cut = pages.zip(texts).filter { (page, text) -> text != page.text }
        if (cut.isNotEmpty()) emit(AnswerStep.Cut(cut.map { (page, _) -> page.path.nameWithoutExtension }))

        emitAll(
            streamedReply(
                llmEngine,
                FoundAnswerPrompt.answer(question, found),
                GenerationOptions(ANSWER_TOKENS, 0f)
            )
        )
    }

    private fun shown(page: ClippedPage, text: String): String = "Note ${page.path.nameWithoutExtension}:\n$text"

    // The tokens left for the pages' text beside [prompt], which has all but it.
    private suspend fun roomIn(prompt: List<ChatMessage>): Int {
        val fixed = prompt.sumOf { llmEngine.countTokens(it.text) }
        return (ModelProfile.of(llmEngine).loopTokens - ANSWER_TOKENS - MARGIN_TOKENS - fixed).coerceAtLeast(0)
    }

    private companion object {
        // The chat template's own tokens around the messages.
        const val MARGIN_TOKENS = 64
        const val ANSWER_TOKENS = 800
    }
}
