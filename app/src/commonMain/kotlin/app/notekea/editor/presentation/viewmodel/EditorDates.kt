package app.notekea.editor.presentation.viewmodel

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.domain.time.LocalMoment
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Now and today where the user is, from the injected [clock]: when the note was saved, its file's times for Note info,
 * and the date a new date property takes.
 */
internal class EditorDates(
    private val localCalendar: LocalCalendar,
    private val clock: Clock
) {
    fun now(): LocalMoment = momentOf(instant = clock.now())

    fun today(): CalendarDate = now().date

    fun momentOf(instant: Instant): LocalMoment = localCalendar.momentOf(instant = instant)
}
