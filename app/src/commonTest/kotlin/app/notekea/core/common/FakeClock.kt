package app.notekea.core.common

import kotlin.time.Clock
import kotlin.time.Instant

class FakeClock(var currentTime: Instant) : Clock {
    override fun now(): Instant = currentTime
}
