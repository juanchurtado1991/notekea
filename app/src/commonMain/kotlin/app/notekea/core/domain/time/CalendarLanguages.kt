package app.notekea.core.domain.time

interface CalendarLanguages {
    /** The computer's own language comes first, empty when unknown; the first call may be slow. */
    fun all(): List<List<CalendarNames>>
}
