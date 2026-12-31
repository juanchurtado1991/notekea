package app.notekea.feature.chat.domain.sources

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LongText
import app.notekea.feature.chat.domain.answer.AnswerStep
import app.notekea.feature.chat.domain.answer.streamedReply
import app.notekea.feature.chat.domain.context.ModelProfile
import app.notekea.feature.chat.domain.prompt.FoundAnswerPrompt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class AnswerFromPagesUseCase(private val llmEngine: LlmEngine) {
    operator fun invoke(question: String, pages: List<ClippedPage>): Flow<AnswerStep> = flow {
        val room = roomIn(FoundAnswerPrompt.answer(question, pages.map { shown(it, LongText.CUT) }))
        val texts = pages.map { LongText.cut(it.text, room / pages.size.coerceAtLeast(1), llmEngine) }
        val found = pages.zip(texts) { page, text -> shown(page, text) }

        val cut = pages.zip(texts).filter { (page, text) -> text != page.text }
        if (cut.isNotEmpty()) emit(AnswerStep.ReadInPart(cut.map { (page, _) -> page.path.nameWithoutExtension }))

        emitAll(
            streamedReply(
                llmEngine,
                FoundAnswerPrompt.answer(question, found),
                GenerationOptions(ANSWER_TOKENS, 0f)
            )
        )
    }

    private fun shown(page: ClippedPage, text: String): String = "Note ${page.path.nameWithoutExtension}:\n$text"

    private suspend fun roomIn(prompt: List<ChatMessage>): Int {
        val fixed = prompt.sumOf { llmEngine.countTokens(it.text) }
        return (ModelProfile.of(llmEngine).loopTokens - ANSWER_TOKENS - MARGIN_TOKENS - fixed).coerceAtLeast(0)
    }

    private companion object {
        const val MARGIN_TOKENS = 64
        const val ANSWER_TOKENS = 800
    }
}
