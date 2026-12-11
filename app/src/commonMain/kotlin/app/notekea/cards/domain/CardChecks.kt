package app.notekea.cards.domain

import app.notekea.core.domain.figures.BackedFigures
import app.notekea.core.llm.domain.LlmEngine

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

    /** [card]'s answer says only what its question writes: "What is the renovation budget?", "Renovation budget". */
    fun isEcho(card: ProposedCard): Boolean = CardWords
        .of(text = card.answer)
        .all { CardWords.writes(text = card.question, word = it) }

    /**
     * [card]'s question writes its subject, studied without the note: "the rent of the flat at Toledo 14". A word of
     * the line's [headings] says where in the note, not what: "Arepas (Ingredients)" is named by "arepas" alone, but
     * some word of the subject is always written.
     */
    fun isNamed(card: ProposedCard, headings: List<String> = emptyList()): Boolean {
        val subject = CardWords.namingOf(text = card.subject)
        val placed = headings.flatMap { CardWords.namingOf(text = it) }.toSet()
        val written = subject.filter { CardWords.writes(text = card.question, word = it) }
        val unwritten = subject - written.toSet() - placed
        return written.isNotEmpty() && unwritten.isEmpty()
    }

    /** [card]'s answer says nothing its sentence or subject does not: "paved" is not in "Cherry Creek path". */
    fun isSourced(card: ProposedCard): Boolean {
        // Figures are [isFigured]'s: "1,500" and "1500" are one figure.
        val words = CardWords.namingOf(text = card.answer).filterNot { word ->
            word.any { it.isDigit() }
        }

        return words.all { word ->
            CardWords.writes(text = card.sentence, word = word) ||
                CardWords.writes(text = card.subject, word = word)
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

    private companion object {
        const val SUPPORT = -3f
    }
}
