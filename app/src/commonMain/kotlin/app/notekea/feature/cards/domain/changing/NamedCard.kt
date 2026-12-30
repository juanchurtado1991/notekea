package app.notekea.feature.cards.domain.changing

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.cards.domain.making.CardWords
import app.notekea.feature.cards.domain.making.ProposedCard

internal object NamedCard {
    fun of(card: ProposedCard, note: RelativePath): ProposedCard {
        val index = note.parent?.takeIf { it.name == note.nameWithoutExtension }
        val name = index?.bare() ?: note.bare()

        val isTitled = CardWords
            .namingOf(text = note.nameWithoutExtension)
            .all { CardWords.writes(card.question, it) }

        val isAnswered = CardWords
            .namingOf(text = card.answer)
            .all { CardWords.writes(name, it) }

        val isLeft =
            card.question.isBlank() ||
                isTitled ||
                isAnswered

        return if (isLeft) card else card.copy("$name: ${card.question}")
    }
}
