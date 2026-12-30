package app.notekea.feature.editor.presentation.viewmodel

import app.notekea.core.common.time.CalendarDate
import app.notekea.core.common.time.LocalCalendar
import app.notekea.core.common.time.LocalMoment
import kotlin.time.Clock
import kotlin.time.Instant

internal class EditorDates(private val localCalendar: LocalCalendar, private val clock: Clock) {
    fun now(): LocalMoment = momentOf(clock.now())

    fun today(): CalendarDate = now().date

    fun momentOf(instant: Instant): LocalMoment = localCalendar.momentOf(instant)
}
