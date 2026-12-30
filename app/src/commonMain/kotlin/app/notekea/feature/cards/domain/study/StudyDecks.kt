package app.notekea.feature.cards.domain.study

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf

object StudyDecks {
    fun of(due: List<StudyCard>, cards: List<StudyCard>): List<FolderDeck> {
        val counts = due.groupingBy { it.note.topFolder }.eachCount()

        return cards
            .map { it.note.topFolder }
            .distinct()
            .sortedWith(compareBy({ it.isRoot }, { nameKeyOf(it.value) }))
            .map {
                FolderDeck(it, counts[it] ?: 0)
            }
    }

    fun inDeck(cards: List<StudyCard>, deck: RelativePath?): List<StudyCard> = if (deck == null) {
        cards
    } else {
        cards.filter { it.note.topFolder == deck }
    }
}
