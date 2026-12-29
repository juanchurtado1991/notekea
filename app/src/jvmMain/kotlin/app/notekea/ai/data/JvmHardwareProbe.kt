package app.notekea.ai.data

import app.notekea.ai.domain.Hardware
import app.notekea.ai.domain.HardwareProbe
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.platform.domain.OperatingSystem
import com.sun.management.OperatingSystemMXBean
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.lang.management.ManagementFactory
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.listDirectoryEntries
import kotlin.math.ceil

/**
 * [HardwareProbe] on the JVM: the RAM as people know its size, and a GPU's video memory from `nvidia-smi`
 * (NVIDIA, Linux and Windows) or `/sys/class/drm` (AMD, Linux). A Mac (Apple silicon, the only one the natives run
 * on) reports none: its GPU shares the RAM. Other GPUs are not read.
 */
class JvmHardwareProbe(
    private val operatingSystem: OperatingSystem,
    private val readCommand: (List<String>) -> ByteArray?,
    private val dispatchers: AppDispatchers,
    private val drmFolder: Path = Path.of(DRM_FOLDER)
) : HardwareProbe {
    // The machine does not change while the app runs: read once, not before every reply (nvidia-smi each time).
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

    // A Mac shows all it has, in sizes no other computer comes in (18, 36); the others hide what the system reserves.
    internal fun memoryGb(visibleBytes: Long): Int =
        if (operatingSystem == OperatingSystem.MACOS) roundedGb(visibleBytes) else installedGb(visibleBytes)

    private fun videoMemoryGb(): Int? = when (operatingSystem) {
        OperatingSystem.MACOS -> null
        OperatingSystem.WINDOWS -> nvidiaGb()
        OperatingSystem.LINUX -> nvidiaGb() ?: amdGb()
    }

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
        private val USUAL_SIZES_GB = listOf(4, 6, 8, 12, 16, 24, 32, 48, 64, 96, 128)

        /** The usual RAM size at or above [visibleBytes], or the gibibytes rounded up past the largest one. */
        fun installedGb(visibleBytes: Long): Int {
            val visible = ceil(visibleBytes / GIBIBYTE).toInt()
            return USUAL_SIZES_GB.firstOrNull { it >= visible } ?: visible
        }
    }
}
