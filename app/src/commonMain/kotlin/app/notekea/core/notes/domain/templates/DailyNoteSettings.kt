package app.notekea.core.notes.domain.templates

import app.notekea.core.domain.time.MomentFormat

/**
 * As Obsidian keeps them: [folder] empty for the vault root, [format] in Moment.js and may hold `/`, [template] a path
 * without `.md` or null. A vault without the file uses [DEFAULT].
 */
data class DailyNoteSettings(
    val folder: String,
    val format: String,
    val template: String?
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
