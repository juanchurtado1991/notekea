package app.notekea.feature.ai.domain

interface HardwareProbe {
    suspend fun probe(): Hardware
}
