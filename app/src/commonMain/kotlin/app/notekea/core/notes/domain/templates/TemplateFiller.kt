package app.notekea.core.notes.domain.templates

import app.notekea.core.domain.time.CalendarNames
import app.notekea.core.domain.time.LocalMoment
import app.notekea.core.domain.time.MomentFormat

/** Text other than Obsidian's variables stays, as does a variable whose format Notekea cannot write. */
class TemplateFiller {
    private val dailyNotes = DailyNotes()

    fun fillAsDays(
        template: String,
        moment: LocalMoment,
        title: String,
        days: DailyNoteSettings,
        dateFormat: String = days.format,
        timeFormat: String = MomentFormat.SHORT_TIME
    ): String {
        fun filledIn(language: CalendarNames): String = fill(template, moment, title, dateFormat, timeFormat, language)

        return dailyNotes
            .writersOf(moment.date, days)
            .map { filledIn(it) }
            .distinctBy { it.lowercase() }
            .singleOrNull() ?: filledIn(CalendarNames.ENGLISH)
    }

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
        private val VARIABLE = Regex("\\{\\{\\s*(date|time|title)\\s*(?::([^}]*?))?\\s*}}", RegexOption.IGNORE_CASE)
    }
}
