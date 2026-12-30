package app.notekea.feature.ai.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.feature.ai.domain.Hardware
import app.notekea.feature.ai.domain.HardwareProbe
import com.sun.management.OperatingSystemMXBean
import java.lang.management.ManagementFactory
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.listDirectoryEntries
import kotlin.math.ceil
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** A Mac reports no video memory, as its GPU shares the RAM; other GPUs are not read. */
class JvmHardwareProbe(
    private val operatingSystem: OperatingSystem,
    private val readCommand: (List<String>) -> ByteArray?,
    private val isGpuUsable: () -> Boolean,
    private val dispatchers: AppDispatchers,
    private val drmFolder: Path = Path.of(DRM_FOLDER)
) : HardwareProbe {
    private val probing = Mutex()
    private var probed: Hardware? = null

    override suspend fun probe(): Hardware = probing.withLock {
        probed ?: withContext(context = dispatchers.io) {
            val bean = ManagementFactory.getOperatingSystemMXBean() as OperatingSystemMXBean

            Hardware(
                memoryGb(bean.totalMemorySize),
                videoMemoryGb(),
                operatingSystem == OperatingSystem.MACOS
            )
        }.also { probed = it }
    }

    // A Mac shows all its RAM (18, 36 GB); other systems hide what the system reserves.
    internal fun memoryGb(visibleBytes: Long): Int =
        if (operatingSystem == OperatingSystem.MACOS) roundedGb(visibleBytes) else installedGb(visibleBytes)

    private fun videoMemoryGb(): Int? = when (operatingSystem) {
        OperatingSystem.MACOS -> null
        OperatingSystem.WINDOWS -> nvidiaGb()
        OperatingSystem.LINUX -> nvidiaGb() ?: amdGb()
    }?.takeIf { isGpuUsable() }

    private fun nvidiaGb(): Int? = readCommand(NVIDIA_QUERY)
        ?.decodeToString()
        ?.lines()
        ?.mapNotNull { it.trim().toLongOrNull() }
        ?.maxOrNull()
        ?.let { mebibytes -> roundedGb(mebibytes * MEBIBYTE) }

    private fun amdGb(): Int? = runCatching {
        drmFolder
            .listDirectoryEntries(glob = CARD_GLOB)
            .map { it.resolve(AMD_VRAM_FILE) }
            .filter { Files.isRegularFile(it) }
            .mapNotNull { Files.readString(it).trim().toLongOrNull() }
            .maxOrNull()
    }.getOrNull()
        ?.let { roundedGb(it) }
        ?.takeIf { it > 0 }

    private fun roundedGb(bytes: Long): Int = Math.round(bytes.toDouble() / GIBIBYTE).toInt()

    companion object {
        private const val AMD_VRAM_FILE = "device/mem_info_vram_total"
        private const val CARD_GLOB = "card[0-9]*"
        private const val DRM_FOLDER = "/sys/class/drm"
        private const val GIBIBYTE = 1073741824.0
        private const val MEBIBYTE = 1048576L
        private val NVIDIA_QUERY = listOf("nvidia-smi", "--query-gpu=memory.total", "--format=csv,noheader,nounits")

        // A computer holds one module or two, not always alike: 8 and 32 make 40.
        private val MODULES_GB = listOf(2, 4, 8, 16, 24, 32, 48, 64)
        private val SIZES_GB = (MODULES_GB + MODULES_GB.flatMap { one -> MODULES_GB.map { one + it } }).sorted()

        fun installedGb(visibleBytes: Long): Int {
            val visible = ceil(visibleBytes / GIBIBYTE).toInt()
            return SIZES_GB.firstOrNull { it >= visible } ?: visible
        }
    }
}
