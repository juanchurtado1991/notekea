package app.notekea.cards.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.core.notes.domain.TextFolder

/**
 * A hard card written anew from its note's sentence: the model writes other wordings ([RewritePrompt]), and the first
 * that asks something new and passes [CardChecks] is proposed. Null with no sentence, no model, or no wording passing.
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

        val old = TextFolder.lettersAndDigits(card.question)

        // Checked and written as the model wrote it, as a new card is; told from the old one, named or not.
        return reader
            .read(json = json)
            .orEmpty()
            .map { ProposedCard(it.question, it.answer, sentence) }
            .filter {
                it.question.isNotBlank() && it.answer.isNotBlank()
            }.filter {
                val named = NamedCard.of(it, card.note).question
                TextFolder.lettersAndDigits(it.question) != old && TextFolder.lettersAndDigits(named) != old
            }.firstOrNull {
                checks.isFigured(it) &&
                    checks.isSourced(it) &&
                    checks.isLimited(it) &&
                    checks.isBacked(it)
            }
    }

    private companion object {
        const val MAX_TOKENS = 400
        const val TEMPERATURE = 0.7f
    }
}
