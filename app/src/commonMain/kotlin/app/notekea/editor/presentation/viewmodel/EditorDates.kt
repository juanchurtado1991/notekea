package app.notekea.editor.presentation.viewmodel

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.domain.time.LocalMoment
import kotlin.time.Clock
import kotlin.time.Instant

/** Now and today in the user's zone, from the injected [clock]. */
internal class EditorDates(
    private val localCalendar: LocalCalendar,
    private val clock: Clock
) {
    fun now(): LocalMoment = momentOf(clock.now())

    fun today(): CalendarDate = now().date

    fun momentOf(instant: Instant): LocalMoment = localCalendar.momentOf(instant)
}
