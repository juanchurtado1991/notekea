package app.notekea.cards.domain

import app.notekea.core.notes.domain.RelativePath

/**
 * A card as it is judged, saying which note it is of: the note's folders and title before a question that does not
 * write the title, "Pisos/Delicias 40: ¿Cuándo empezó el contrato?". Judged so, never written so (2026-12-07).
 */
internal object NamedCard {
    fun of(card: ProposedCard, note: RelativePath): ProposedCard {
        // A folder's own note, its index, is named once: "Huerta/Huerta" says nothing "Huerta" does not.
        val index = note.parent?.takeIf { it.name == note.nameWithoutExtension }
        val name = index?.bare() ?: note.bare()

        val isTitled = CardWords
            .namingOf(text = note.nameWithoutExtension)
            .all { CardWords.writes(text = card.question, word = it) }

        // "Who teaches me Japanese?" of the note People/Kenji Mori: its name before the question would answer it.
        val isAnswered = CardWords
            .namingOf(text = card.answer)
            .all { CardWords.writes(text = name, word = it) }

        val isLeft =
            card.question.isBlank() ||
                isTitled ||
                isAnswered

        return if (isLeft) card else card.copy(question = "$name: ${card.question}")
    }
}
