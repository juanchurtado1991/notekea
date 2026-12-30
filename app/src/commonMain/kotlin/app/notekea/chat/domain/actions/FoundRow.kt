package app.notekea.chat.domain.actions

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath

data class FoundRow(
    val note: RelativePath,
    val cells: List<String> = emptyList(),
    val line: Int? = null,
    val due: String? = null,
    val date: CalendarDate? = null
)
