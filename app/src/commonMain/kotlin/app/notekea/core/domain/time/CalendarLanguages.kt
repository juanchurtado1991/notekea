package app.notekea.core.domain.time

/** The names of days and months in the languages the platform knows. */
interface CalendarLanguages {
    /**
     * Each language with the ways it writes its names, the one beside a day first. The computer's own language comes
     * first, with none when they are not known. May take a moment the first time.
     */
    fun all(): List<List<CalendarNames>>
}
