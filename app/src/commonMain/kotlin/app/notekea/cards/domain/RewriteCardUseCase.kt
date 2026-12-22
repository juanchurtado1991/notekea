package app.notekea.cards.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion

/**
 * A hard card written anew from the note's sentence it comes from (4.6, plan step 4): the model writes other wordings
 * ([RewritePrompt]), and the first that asks something new and passes a new card's checks ([CardChecks]) is proposed,
 * as the model wrote it. Null with no sentence, one the note dropped, no model, or no wording passing.
 */
class RewriteCardUseCase(
    private val llmEngine: LlmEngine,
    private val reader: CardsReader
) {
    private val checks = CardChecks(llmEngine)

    suspend operator fun invoke(card: StudyCard): ProposedCard? {
        val sentence = card.source
        if (sentence == null || card.isOutdated) return null
        if (llmEngine.readiness() is Outcome.Failure) return null

        val json = ModelQuestion.jsonOf(
            llmEngine,
            RewritePrompt.messages(sentence, card),
            MAX_TOKENS,
            RewritePrompt.SCHEMA,
            TEMPERATURE
        ) ?: return null

        val old = keyOf(card.question)

        // Checked and written as the model wrote it, as a new card is; told from the old one, named or not.
        return reader
            .read(json = json)
            .orEmpty()
            .map { ProposedCard(it.question, it.answer, sentence) }
            .filter {
                it.question.isNotBlank() && it.answer.isNotBlank()
            }.filter {
                val named = NamedCard.of(it, card.note).question
                keyOf(text = it.question) != old && keyOf(text = named) != old
            }.firstOrNull {
                checks.isFigured(it) &&
                    checks.isSourced(it) &&
                    checks.isLimited(it) &&
                    checks.isBacked(it)
            }
    }

    // Two questions are the same when only their case, spaces or punctuation differ.
    private fun keyOf(text: String): String = text.lowercase().filter { it.isLetterOrDigit() }

    private companion object {
        const val MAX_TOKENS = 400
        const val TEMPERATURE = 0.7f
    }
}
