package app.notekea.cards.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText
import kotlin.random.Random

/**
 * A card made a multiple choice question: three wrong answers the chat model writes ([ChoicesPrompt]), each different
 * from the others and the right answer and shaped like it ([ChoiceShape]), asked for again once when too few are, then
 * shuffled with it. Null otherwise: the card is then asked as before, its answer shown on request.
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

        repeat(times = TRIES) {
            if (wrong.size < ChoicesPrompt.WRONG_ANSWERS) {
                val written = writtenFor(card = card) ?: return null

                wrong += written.filter { option ->
                    ChoiceShape.isAlike(wrong = option, right = right) &&
                        (wrong + right).none { keyOf(text = it) == keyOf(text = option) }
                }
            }
        }

        if (wrong.size < ChoicesPrompt.WRONG_ANSWERS) return null

        val options = wrong
            .take(n = ChoicesPrompt.WRONG_ANSWERS)
            .plus(element = right)
            .shuffled(random = random)

        return CardChoices(
            options = options,
            correct = options.indexOf(element = right)
        )
    }

    // The wrong answers of one reply, trimmed and each once; null when the model fails.
    private suspend fun writtenFor(card: StudyCard): List<String>? {
        val json = try {
            ReplyText.of(
                llmEngine = llmEngine,
                messages = ChoicesPrompt.messages(card = card),
                options = GenerationOptions(
                    maxTokens = MAX_TOKENS,
                    temperature = TEMPERATURE,
                    jsonSchema = ChoicesPrompt.SCHEMA
                )
            )
        } catch (_: LlmException) {
            return null
        }

        return reader
            .read(json = json)
            .orEmpty()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { keyOf(text = it) }
    }

    // Two answers are the same when only their case, spaces or punctuation differ.
    private fun keyOf(text: String): String = text.lowercase().filter { it.isLetterOrDigit() }

    private companion object {
        const val MAX_TOKENS = 200
        const val TEMPERATURE = 0.7f
        const val TRIES = 2
    }
}
