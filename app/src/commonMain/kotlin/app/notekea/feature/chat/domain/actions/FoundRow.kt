package app.notekea.feature.chat.domain.actions

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate

data class FoundRow(
    val note: RelativePath,
    val cells: List<String> = emptyList(),
    val line: Int? = null,
    val due: String? = null,
    val date: CalendarDate? = null
)
