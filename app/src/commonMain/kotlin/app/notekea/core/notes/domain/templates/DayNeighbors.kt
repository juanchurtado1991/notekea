package app.notekea.core.notes.domain.templates

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath

data class DayNeighbors(
    val date: CalendarDate,
    val previous: RelativePath?,
    val next: RelativePath?
)
