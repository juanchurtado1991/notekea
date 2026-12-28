package app.notekea.core.notes.domain.templates

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.CalendarNames
import app.notekea.core.domain.time.MomentFormat
import app.notekea.core.notes.domain.RelativePath

/**
 * As Obsidian keeps them: [folder] empty for the vault root, [format] in Moment.js and may hold `/`, [template] a path
 * without `.md` or null. A vault without the file uses [DEFAULT]. What Obsidian does not write down is learned from the
 * vault's notes ([DailyNoteLanguages]): the [languages] they are named in, never empty; the [writers] among them that
 * may name a new one, several when nothing tells them apart; the [days] that have a note; and by day, the [unclear]
 * notes that may be its, their names not read for certain.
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
