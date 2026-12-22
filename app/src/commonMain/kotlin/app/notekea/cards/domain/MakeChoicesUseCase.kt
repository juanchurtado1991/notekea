package app.notekea.cards.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.core.notes.domain.TextFolder
import kotlin.random.Random

/**
 * A card as a multiple choice question: three wrong answers the model writes ([ChoicesPrompt]), distinct and shaped
 * like the right one ([ChoiceShape]), asked for again once when too few, then shuffled with it. Null when that fails.
 */
class MakeChoicesUseCase(
    private val llmEngine: LlmEngine,
    private val reader: ChoicesReader,
    private val random: Random = Random.Default
) {
    suspend operator fun invoke(card: StudyCard): CardChoices? {
        if (llmEngine.readiness() is Outcome.Failure) return null

        val right = card.answer.trim()
        val wrong = mutableListOf<String>()

        repeat(TRIES) {
            if (wrong.size < ChoicesPrompt.WRONG_ANSWERS) {
                val written = writtenFor(card) ?: return null

                wrong += written.filter { option ->
                    ChoiceShape.isAlike(option, right) &&
                        (wrong + right).none { TextFolder.lettersAndDigits(it) == TextFolder.lettersAndDigits(option) }
                }
            }
        }

        if (wrong.size < ChoicesPrompt.WRONG_ANSWERS) return null

        val options = wrong
            .take(n = ChoicesPrompt.WRONG_ANSWERS)
            .plus(element = right)
            .shuffled(random)

        return CardChoices(
            options,
            options.indexOf(right)
        )
    }

    // The wrong answers of one reply, trimmed and each once; null when the model fails.
    private suspend fun writtenFor(card: StudyCard): List<String>? {
        val json = ModelQuestion.jsonOf(
            llmEngine,
            ChoicesPrompt.messages(card),
            MAX_TOKENS,
            ChoicesPrompt.SCHEMA,
            TEMPERATURE
        ) ?: return null

        return reader
            .read(json = json)
            .orEmpty()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { TextFolder.lettersAndDigits(it) }
    }

    private companion object {
        const val MAX_TOKENS = 200
        const val TEMPERATURE = 0.7f
        const val TRIES = 2
    }
}
