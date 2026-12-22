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
        .missingIn(card.answer, listOf(card.sentence))
        .isEmpty()

    /** [card]'s answer keeps every limit of its sentence near what it copies: "hasta … cada año". */
    fun isLimited(card: ProposedCard): Boolean = CardLimits.droppedIn(card.answer, card.sentence).isEmpty()

    /** [card]'s answer says only what its question writes: "What is the renovation budget?", "Renovation budget". */
    fun isEcho(card: ProposedCard): Boolean = CardWords
        .of(text = card.answer)
        .all { CardWords.writes(card.question, it) }

    /**
     * [card]'s question writes its subject, studied without the note: "the rent of the flat at Toledo 14". A subject
     * that adds the line's own section ("Arepas (Ingredients)") is named when [asked], the question as the model wrote
     * it, writes the rest, and the rest is what an outer heading names: the arepas, never the rent of "Delicias 40".
     */
    fun isNamed(
        card: ProposedCard,
        headings: List<String> = emptyList(),
        asked: String = card.question
    ): Boolean {
        val subject = CardWords.namingOf(card.subject)
        if (subject.isEmpty()) return false
        if (subject.all { CardWords.writes(card.question, it) }) return true
        val note = headings.firstOrNull()
        if (isNoteOfKind(card.subject, asked, note)) return true
        val section = headings.lastOrNull() ?: return false
        val outer = headings.dropLast(n = 1).joinToString(" ")
        val rest = subject.filterNot { CardWords.writes(section, it) }
        val isOuter = rest.any { CardWords.writes(outer, it) }
        return isOuter && rest.all { CardWords.writes(asked, it) }
    }

    // "Deep Work (book)": the note's own name, its kind beside it, is named by the note's name; the author's card of
    // a book was left out as unnamed (a fresh batch's 14, batch 18v). A gloss of another subject is not left out.
    // [asked] is the question as the model wrote it, without the note's name the card is shown with.
    private fun isNoteOfKind(subject: String, asked: String, note: String?): Boolean {
        if (note == null || !GLOSS.containsMatchIn(subject)) return false
        val named = CardWords.namingOf(GLOSS.replace(subject, " "))
        val isNote = named.isNotEmpty() && named == CardWords.namingOf(note)
        return isNote && named.all { CardWords.writes(asked, it) }
    }

    /** [card]'s answer says nothing its sentence or subject does not: "paved" is not in "Cherry Creek path". */
    fun isSourced(card: ProposedCard): Boolean {
        // Figures are [isFigured]'s: "1,500" and "1500" are one figure.
        val words = CardWords.namingOf(text = card.answer).filterNot { word ->
            word.any { it.isDigit() }
        }

        return words.all { word ->
            CardWords.writes(card.sentence, word) ||
                CardWords.writes(card.subject, word)
        }
    }

    suspend fun isBacked(card: ProposedCard): Boolean {
        val score = llmEngine.rerank(
            "${card.question} ${card.answer}",
            listOf(card.sentence)
        )

        val best = score.valueOrNull()?.firstOrNull() ?: Float.NEGATIVE_INFINITY

        return best >= SUPPORT
    }

    private companion object {
        const val SUPPORT = -3f
        val GLOSS = Regex("\\([^)]*\\)")
    }
}
