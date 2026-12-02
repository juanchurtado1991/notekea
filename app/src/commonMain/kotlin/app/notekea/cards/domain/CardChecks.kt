package app.notekea.cards.domain

import app.notekea.core.domain.figures.BackedFigures
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.TextFolder

/**
 * The checks a card the model writes must pass against its sentence, whether made new or written anew: every figure
 * of its answer is the sentence's, and the reranker finds the sentence backs it, as 3.5 checks answers.
 */
class CardChecks(private val llmEngine: LlmEngine) {
    /** Every figure of [card]'s answer is its sentence's, or one worked from them. */
    fun isFigured(card: ProposedCard): Boolean = BackedFigures
        .missingIn(text = card.answer, sources = listOf(card.sentence))
        .isEmpty()

    /** [card]'s answer keeps every limit of its sentence near what it copies: "hasta … cada año". */
    fun isLimited(card: ProposedCard): Boolean =
        CardLimits.droppedIn(answer = card.answer, sentence = card.sentence).isEmpty()

    /** [card]'s answer says its question again: "Is one bucket enough?" answered "Is one bucket enough?". */
    fun isEcho(card: ProposedCard): Boolean =
        wordsOf(text = card.answer) == wordsOf(text = card.question)

    /** [card]'s question writes its subject, studied without the note: "the rent of the flat at Toledo 14". */
    fun isNamed(card: ProposedCard): Boolean {
        val subject = namingOf(text = card.subject)
        return subject.isNotEmpty() && subject.all { writes(text = card.question, word = it) }
    }

    /** [card]'s answer says nothing its sentence or subject does not: "paved" is not in "Cherry Creek path". */
    fun isSourced(card: ProposedCard): Boolean {
        // Figures are [isFigured]'s: "1,500" and "1500" are one figure.
        val words = namingOf(text = card.answer).filterNot { word ->
            word.any { it.isDigit() }
        }

        return words.all { word ->
            writes(text = card.sentence, word = word) || writes(text = card.subject, word = word)
        }
    }

    suspend fun isBacked(card: ProposedCard): Boolean {
        val score = llmEngine.rerank(
            query = "${card.question} ${card.answer}",
            texts = listOf(card.sentence)
        )

        val best = score.valueOrNull()?.firstOrNull() ?: Float.NEGATIVE_INFINITY

        return best >= SUPPORT
    }

    // The words of [text] that name something: of four letters or more, or with a digit ("Delicias 40"); "de" or
    // "the" name nothing. A text of short words only, "Ana", is named by all of them.
    private fun namingOf(text: String): List<String> {
        val words = wordsOf(text = text)

        val naming = words.filter { word ->
            word.length >= NAMING || word.any { it.isDigit() }
        }

        return naming.ifEmpty { words }
    }

    // Whether [text] writes [word], or a form of it.
    private fun writes(text: String, word: String): Boolean =
        wordsOf(text = text).any { isFormOf(one = it, other = word) }

    // Two forms of one word share their start and differ only in their ending, two letters at most: "entregado" is
    // "entregada" and "vendidos" is "vendido"; "contrato" is not "contraseña".
    private fun isFormOf(one: String, other: String): Boolean {
        val shared = one.commonPrefixWith(other = other).length
        val isEnding = one.length - shared <= ENDING && other.length - shared <= ENDING
        return one == other || (shared >= STEM && isEnding)
    }

    private fun wordsOf(text: String): List<String> = WORD
        .findAll(input = TextFolder.fold(text = text))
        .map { it.value }
        .toList()

    private companion object {
        const val SUPPORT = -3f
        const val NAMING = 4
        const val STEM = 5
        const val ENDING = 2
        val WORD = Regex(pattern = "[\\p{L}\\p{N}]+")
    }
}
