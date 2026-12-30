package app.notekea.core.notes.domain.templates

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate

data class DayNeighbors(
    val date: CalendarDate,
    val previous: RelativePath?,
    val next: RelativePath?
)
