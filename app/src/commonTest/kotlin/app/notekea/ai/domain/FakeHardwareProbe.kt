package app.notekea.ai.domain

class FakeHardwareProbe(
    var hardware: Hardware = Hardware(16, null)
) : HardwareProbe {
    override suspend fun probe(): Hardware = hardware
}
