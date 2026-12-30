package app.notekea.cards.presentation

import app.notekea.cards.domain.FolderDeck
import app.notekea.cards.domain.StudyCard
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath

data class StudyState(
    val isLoading: Boolean = true,
    val due: List<StudyCard> = emptyList(),
    val shown: ShownCard = ShownCard(),
    val reviewed: Int = 0,
    val total: Int = 0,
    val nextDate: CalendarDate? = null,
    val deck: RelativePath? = null,
    val decks: List<FolderDeck> = emptyList(),
    val allDue: Int = 0,
    val hasFailed: Boolean = false
) {
    val current: StudyCard? get() = due.firstOrNull()

    val position: Int get() = reviewed + 1
    val sitting: Int get() = reviewed + due.size
}
