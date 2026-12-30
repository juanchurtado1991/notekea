package app.notekea.core.notes.domain.templates

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.common.time.CalendarNames
import app.notekea.core.common.time.MomentFormat

/**
 * [folder] is empty for the vault root; [format] is Moment.js and may hold `/`; [template] lacks `.md`; [languages] is
 * never empty.
 */
data class DailyNoteSettings(
    val folder: String,
    val format: String,
    val template: String?,
    val languages: List<CalendarNames> = listOf(CalendarNames.ENGLISH),
    val writers: List<CalendarNames> = languages.take(1),
    val days: Map<CalendarDate, RelativePath> = emptyMap(),
    val unclear: Map<CalendarDate, List<RelativePath>> = emptyMap()
) {
    companion object {
        const val DEFAULT_FOLDER = "journal"
        val DEFAULT = DailyNoteSettings(
            DEFAULT_FOLDER,
            MomentFormat.ISO_DATE,
            null
        )
    }
}
