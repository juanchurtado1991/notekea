package app.notekea.core.common.time

import kotlin.time.Instant

interface LocalCalendar {
    fun momentOf(instant: Instant): LocalMoment
}
