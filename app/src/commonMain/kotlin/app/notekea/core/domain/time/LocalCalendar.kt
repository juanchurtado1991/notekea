package app.notekea.core.domain.time

import kotlin.time.Instant

interface LocalCalendar {
    fun momentOf(instant: Instant): LocalMoment
}
