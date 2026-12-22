package app.notekea.ai.domain

interface HardwareProbe {
    suspend fun probe(): Hardware
}
