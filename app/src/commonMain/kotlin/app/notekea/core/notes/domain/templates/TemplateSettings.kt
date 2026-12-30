package app.notekea.core.notes.domain.templates

import app.notekea.core.common.time.MomentFormat

data class TemplateSettings(
    val folder: String,
    val dateFormat: String,
    val timeFormat: String
) {
    companion object {
        const val DEFAULT_FOLDER = "templates"
        val DEFAULT = TemplateSettings(
            DEFAULT_FOLDER,
            MomentFormat.ISO_DATE,
            MomentFormat.SHORT_TIME
        )
    }
}
