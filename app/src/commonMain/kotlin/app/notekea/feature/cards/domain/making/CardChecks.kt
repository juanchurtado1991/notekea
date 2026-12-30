package app.notekea.feature.cards.domain.making

import app.notekea.core.common.figures.BackedFigures
import app.notekea.core.llm.domain.LlmEngine

class CardChecks(private val llmEngine: LlmEngine) {
    fun isFigured(card: ProposedCard): Boolean = BackedFigures
        .missingIn(card.answer, listOf(card.sentence))
        .isEmpty()

    fun isLimited(card: ProposedCard): Boolean = CardLimits.droppedIn(card.answer, card.sentence).isEmpty()

    fun isEcho(card: ProposedCard): Boolean = CardWords
        .of(text = card.answer)
        .all { CardWords.writes(card.question, it) }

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

    // A note's own name with its kind in parentheses, "Deep Work (book)", counts as naming the note.
    private fun isNoteOfKind(subject: String, asked: String, note: String?): Boolean {
        if (note == null || !GLOSS.containsMatchIn(subject)) return false
        val named = CardWords.namingOf(GLOSS.replace(subject, " "))
        val isNote = named.isNotEmpty() && named == CardWords.namingOf(note)
        return isNote && named.all { CardWords.writes(asked, it) }
    }

    fun isSourced(card: ProposedCard): Boolean {
        val words = CardWords.namingOf(text = card.answer).filterNot { word ->
            word.any { it.isDigit() }
        }

        return words.all { word ->
            CardWords.writes(card.sentence, word) ||
                CardWords.writes(card.subject, word)
        }
    }

    suspend fun isBacked(card: ProposedCard): Boolean {
        val score = llmEngine.rerank("${card.question} ${card.answer}", listOf(card.sentence))

        val best = score.valueOrNull()?.firstOrNull() ?: Float.NEGATIVE_INFINITY

        return best >= SUPPORT
    }

    private companion object {
        const val SUPPORT = -3f
        val GLOSS = Regex("\\([^)]*\\)")
    }
}
