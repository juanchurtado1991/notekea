package app.notekea.feature.sync.data

import com.sun.jna.Function
import com.sun.jna.Memory
import com.sun.jna.Platform
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.LinkOption

/** Files OneDrive or iCloud keep online only: they show their name and size, and reading one downloads it. */
internal object OnlineFiles {
    private const val DOS = "dos"
    private const val ATTRIBUTES = "attributes"

    // FILE_ATTRIBUTE_OFFLINE, FILE_ATTRIBUTE_RECALL_ON_OPEN and FILE_ATTRIBUTE_RECALL_ON_DATA_ACCESS
    private const val WINDOWS_ONLINE = 0x441000

    // SF_DATALESS in st_flags, of the stat that every Mac with an Apple chip has.
    private const val MAC_ONLINE = 0x40000000
    private const val STAT_BYTES = 144L
    private const val FLAGS_AT = 116L

    private val macStat by lazy { Function.getFunction("c", "lstat") }

    fun isOnlineOnly(file: File): Boolean = when {
        Platform.isMac() -> macFlagsOf(file) and MAC_ONLINE != 0
        Platform.isWindows() -> windowsAttributesOf(file) and WINDOWS_ONLINE != 0
        else -> false
    }

    fun macFlagsOf(file: File): Int {
        val told = Memory(STAT_BYTES)
        val isTold = macStat.invokeInt(arrayOf(file.path.toByteArray() + 0, told)) == 0
        return if (isTold) told.getInt(FLAGS_AT) else 0
    }

    private fun windowsAttributesOf(file: File): Int = try {
        val told = Files.readAttributes(file.toPath(), "$DOS:$ATTRIBUTES", LinkOption.NOFOLLOW_LINKS)
        told[ATTRIBUTES] as? Int ?: 0
    } catch (_: IOException) {
        0
    }
}
