package app.notekea.core.data

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.domain.time.LocalMoment
import java.time.ZoneId
import kotlin.time.Instant
import kotlin.time.toJavaInstant

class JvmLocalCalendar(private val zone: () -> ZoneId = { ZoneId.systemDefault() }) : LocalCalendar {
    override fun momentOf(instant: Instant): LocalMoment {
        val local = instant.toJavaInstant().atZone(zone()).toLocalDateTime()

        return LocalMoment(
            CalendarDate(
                local.year,
                local.monthValue,
                local.dayOfMonth
            ),
            local.hour,
            local.minute,
            local.second
        )
    }
}
