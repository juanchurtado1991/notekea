package app.notekea.feature.ai.data

import app.notekea.core.platform.domain.OperatingSystem
import com.sun.jna.NativeLibrary
import com.sun.jna.ptr.LongByReference
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

/** What the computer has in it, where the system says so to anyone: what Java sees lacks what the graphics take. */
internal class InstalledMemory(
    private val operatingSystem: OperatingSystem,
    private val dmiRecord: () -> Path = { Path.of(DMI_RECORD) },
    private val windowsKilobytes: () -> Long? = ::kilobytesOfWindows
) {
    fun bytes(): Long? = when (operatingSystem) {
        OperatingSystem.LINUX -> modulesOfLinux()
        OperatingSystem.WINDOWS -> modulesOfWindows()
        OperatingSystem.MACOS -> null
    }

    // JNA fails with one kind of error the first time and with another ever after.
    private fun modulesOfWindows(): Long? = try {
        windowsKilobytes()?.let { it * KIBIBYTE }
    } catch (_: LinkageError) {
        null
    }

    /** What udev read of the firmware's table at boot, which only root can read by itself. */
    private fun modulesOfLinux(): Long? = try {
        Files
            .readAllLines(dmiRecord())
            .mapNotNull {
                MODULE_SIZE
                    .matchEntire(it)
                    ?.groupValues
                    ?.last()
                    ?.toLongOrNull()
            }.takeIf { it.isNotEmpty() }
            ?.sum()
    } catch (_: IOException) {
        null
    }

    private companion object {
        // No valid path on Windows, so only Linux makes one of it.
        const val DMI_RECORD = "/run/udev/data/+dmi:id"
        const val KERNEL = "kernel32"
        const val INSTALLED = "GetPhysicallyInstalledSystemMemory"
        const val KIBIBYTE = 1024L
        val MODULE_SIZE = Regex("E:MEMORY_DEVICE_\\d+_SIZE=(\\d+)")

        fun kilobytesOfWindows(): Long? {
            val kilobytes = LongByReference()
            val isKnown = NativeLibrary.getInstance(KERNEL).getFunction(INSTALLED).invokeInt(arrayOf(kilobytes)) != 0
            return kilobytes.value.takeIf { isKnown }
        }
    }
}
