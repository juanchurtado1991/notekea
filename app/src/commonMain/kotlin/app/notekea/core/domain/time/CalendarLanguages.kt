package app.notekea.core.domain.time

/** The names of days and months in the languages the platform knows. */
interface CalendarLanguages {
    /** The computer's own language first. May take a moment the first time. */
    fun all(): List<CalendarNames>
}
