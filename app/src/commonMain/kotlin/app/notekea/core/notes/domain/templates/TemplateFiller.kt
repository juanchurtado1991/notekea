package app.notekea.core.notes.domain.templates

import app.notekea.core.domain.time.CalendarNames
import app.notekea.core.domain.time.LocalMoment
import app.notekea.core.domain.time.MomentFormat

/**
 * Fills a template as Obsidian does: `{{date}}`, `{{time}}`, `{{title}}`, and `{{date:FORMAT}}`/`{{time:FORMAT}}` with
 * their own Moment.js format, with the names of `language`. Other text stays, and a variable whose format asks for what
 * Notekea cannot write.
 */
class TemplateFiller {
    fun fill(
        template: String,
        moment: LocalMoment,
        title: String,
        dateFormat: String,
        timeFormat: String = MomentFormat.SHORT_TIME,
        language: CalendarNames = CalendarNames.ENGLISH
    ): String = VARIABLE.replace(template) { match ->
        val name = match.groupValues[NAME_GROUP].lowercase()
        val format = match.groups[FORMAT_GROUP]?.value ?: if (name == TIME) timeFormat else dateFormat

        when {
            name == TITLE -> title
            MomentFormat.canWrite(format) -> MomentFormat(language).format(moment, format)
            else -> match.value
        }
    }

    companion object {
        private const val FORMAT_GROUP = 2
        private const val NAME_GROUP = 1
        private const val TIME = "time"
        private const val TITLE = "title"
        private val VARIABLE = Regex(
            "\\{\\{\\s*(date|time|title)\\s*(?::([^}]*?))?\\s*}}",
            RegexOption.IGNORE_CASE
        )
    }
}
