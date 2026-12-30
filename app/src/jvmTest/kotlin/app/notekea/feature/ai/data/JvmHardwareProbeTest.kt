package app.notekea.feature.ai.data

import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.core.platform.domain.OperatingSystem
import java.nio.file.Files
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

@OptIn(ExperimentalPathApi::class)
class JvmHardwareProbeTest {
    private val drm = Files.createTempDirectory(TEMP_PREFIX)

    @AfterTest
    fun tearDown() {
        drm.deleteRecursively()
    }

    private fun probe(
        operatingSystem: OperatingSystem,
        nvidia: String?,
        isGpuUsable: Boolean = true
    ) = JvmHardwareProbe(
        operatingSystem,
        { nvidia?.encodeToByteArray() },
        { isGpuUsable },
        JvmAppDispatchers(),
        drm
    )

    @Test
    fun `the memory the system shows rounds up to the usual size`() {
        val sizes = listOf(7.3, 14.1, 15.6, 22.9, 30.8, 62.5, 200.2).map {
            JvmHardwareProbe.installedGb((it * GIBIBYTE).toLong())
        }

        assertEquals(listOf(8, 16, 16, 24, 32, 64, 201), sizes)
    }

    @Test
    fun `a Mac has the memory it shows, whatever its size`() {
        val mac = probe(OperatingSystem.MACOS, null)

        assertEquals(listOf(8, 18, 24, 36), listOf(8, 18, 24, 36).map { mac.memoryGb((it * GIBIBYTE).toLong()) })
    }

    @Test
    fun `an NVIDIA GPU reports its largest card in gigabytes`() = runBlocking {
        val hardware = probe(OperatingSystem.LINUX, "16311\n8192\n").probe()

        assertEquals(16, hardware.videoMemoryGb)

        assertTrue(hardware.memoryGb > 0)
    }

    @Test
    fun `without nvidia-smi an AMD card is read on Linux, and nothing on macOS`() = runBlocking {
        drm
            .resolve("card0/device")
            .createDirectories()
            .resolve("mem_info_vram_total")
            .writeText("8573157376\n")

        val linux = probe(OperatingSystem.LINUX, null).probe().videoMemoryGb

        val windows = probe(OperatingSystem.WINDOWS, null).probe().videoMemoryGb

        val macos = probe(OperatingSystem.MACOS, "8192").probe().videoMemoryGb

        assertEquals(listOf(8, null, null), listOf(linux, windows, macos))
    }

    @Test
    fun `a card the AI cannot use is no card, so the app says it runs on the processor`() = runBlocking {
        assertEquals(null, probe(OperatingSystem.LINUX, "16311\n", false).probe().videoMemoryGb)
    }

    @Test
    fun `only macOS reports a GPU that shares the RAM`() = runBlocking {
        val shares = OperatingSystem.entries.map {
            probe(it, null).probe().sharesMemoryWithGpu
        }

        assertEquals(OperatingSystem.entries.map { it == OperatingSystem.MACOS }, shares)
    }

    @Test
    fun `two memory modules of any sizes are told, and none is told as more than they make`() {
        val sizes = listOf(38.9, 19.4, 13.9, 46.7, 11.6).map { JvmHardwareProbe.installedGb((it * GIBIBYTE).toLong()) }

        assertEquals(listOf(40, 20, 16, 48, 12), sizes)
    }

    private companion object {
        const val GIBIBYTE = 1073741824.0
        const val TEMP_PREFIX = "notekea-drm"
    }
}
