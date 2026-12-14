package app.notekea.query.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath

/** A note on the board: its [path], its [due] date and [tags], shown on its card. */
data class BoardCard(
    val path: RelativePath,
    val due: CalendarDate? = null,
    val tags: List<String> = emptyList()
)
