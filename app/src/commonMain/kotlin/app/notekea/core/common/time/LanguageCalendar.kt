package app.notekea.core.common.time

/** The names in the language of a [tag] ("de"), one for each country that writes them otherwise. */
internal expect fun calendarNamesOf(tag: String): List<CalendarNames>
