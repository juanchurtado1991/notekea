package app.notekea.feature.cards.domain.study

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate

data class StudyCard(
    val note: RelativePath,
    val line: Int,
    val question: String,
    val answer: String,
    val due: CalendarDate? = null,
    val interval: Int = 0,
    val ease: Int = CardSchedule.START_EASE,
    val source: String? = null,
    val isOutdated: Boolean = false,
    val side: Int = FORWARD
) {
    val isNew: Boolean get() = due == null

    val isStruggling: Boolean get() = !isNew && ease <= CardSchedule.STRUGGLING_EASE

    fun isDue(today: CalendarDate): Boolean = due == null || due <= today

    companion object {
        const val FORWARD = 0

        const val REVERSE = 1
    }
}
