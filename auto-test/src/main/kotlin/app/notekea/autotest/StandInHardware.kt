package app.notekea.autotest

import app.notekea.feature.ai.domain.Hardware
import app.notekea.feature.ai.domain.HardwareProbe

/** The cases expect a computer the chat fits, whatever the memory of the one that runs them. */
class StandInHardware(private val real: HardwareProbe) : HardwareProbe {
    @Volatile
    private var isSmall = false

    fun shrink() {
        isSmall = true
    }

    override suspend fun probe(): Hardware {
        if (isSmall) return Hardware(SMALL_GB, null)
        val found = real.probe()
        return found.copy(memoryGb = found.memoryGb.coerceAtLeast(CHAT_GB))
    }

    private companion object {
        const val SMALL_GB = 8
        const val CHAT_GB = 16
    }
}
