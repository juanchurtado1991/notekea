package app.notekea.feature.cards.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.feature.cards.domain.study.FolderDeck
import app.notekea.feature.cards.domain.study.StudyCard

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
