package app.notekea.core.notes.domain.templates

import app.notekea.core.domain.time.CalendarNames
import app.notekea.core.domain.time.MomentFormat

/**
 * As Obsidian keeps them: [folder] empty for the vault root, [format] in Moment.js and may hold `/`, [template] a path
 * without `.md` or null. A vault without the file uses [DEFAULT]. [languages] are the ones the vault's daily notes are
 * named in, which Obsidian does not write down ([DailyNoteLanguages]): never empty, the one new notes get first.
 */
data class DailyNoteSettings(
    val folder: String,
    val format: String,
    val template: String?,
    val languages: List<CalendarNames> = listOf(CalendarNames.ENGLISH)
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
