package app.notekea.cards.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText

/**
 * A hard card written anew from the note's sentence it comes from (4.6, plan step 4): the model writes other wordings
 * ([RewritePrompt]), and the first that asks something new and passes a new card's checks ([CardChecks]) is proposed,
 * named as a new card is ([NamedCard]). Null with no sentence, one the note dropped, no model, or no wording passing.
 */
class RewriteCardUseCase(
    private val llmEngine: LlmEngine,
    private val reader: CardsReader
) {
    private val checks = CardChecks(llmEngine = llmEngine)

    suspend operator fun invoke(card: StudyCard): ProposedCard? {
        val sentence = card.source
        if (sentence == null || card.isOutdated) return null
        if (llmEngine.readiness() is Outcome.Failure) return null

        val json = try {
            ReplyText.of(
                llmEngine = llmEngine,
                messages = RewritePrompt.messages(sentence = sentence, card = card),
                options = GenerationOptions(
                    maxTokens = MAX_TOKENS,
                    temperature = TEMPERATURE,
                    jsonSchema = RewritePrompt.SCHEMA
                )
            )
        } catch (_: LlmException) {
            return null
        }

        val old = keyOf(text = card.question)

        // Checked and written as the model wrote it, as a new card is; told from the old one, named or not.
        return reader
            .read(json = json)
            .orEmpty()
            .map { ProposedCard(question = it.question, answer = it.answer, sentence = sentence) }
            .filter {
                it.question.isNotBlank() && it.answer.isNotBlank()
            }
            .filter {
                val named = NamedCard.of(card = it, note = card.note).question
                keyOf(text = it.question) != old && keyOf(text = named) != old
            }
            .firstOrNull {
                checks.isFigured(card = it) &&
                    checks.isSourced(card = it) &&
                    checks.isLimited(card = it) &&
                    checks.isBacked(card = it)
            }
    }

    // Two questions are the same when only their case, spaces or punctuation differ.
    private fun keyOf(text: String): String = text.lowercase().filter { it.isLetterOrDigit() }

    private companion object {
        const val MAX_TOKENS = 400
        const val TEMPERATURE = 0.7f
    }
}
