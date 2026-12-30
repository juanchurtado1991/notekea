package app.notekea.core.notes.data

import com.sun.jna.Memory
import com.sun.jna.NativeLibrary
import com.sun.jna.WString
import java.io.File

internal object WindowsRecycleBin {
    private const val LIBRARY = "shell32"
    private const val QUERY = "SHQueryRecycleBinW"
    private const val SUCCESS = 0

    // SHQUERYRBINFO on 64 bits: its own size, the bytes in the bin, and how many entries it holds.
    private const val INFO_BYTES = 24
    private const val BYTES_OFFSET = 8L
    private const val ENTRIES_OFFSET = 16L

    /** What the bin of [file]'s drive holds; null where Windows says there is no bin. */
    fun contentFor(file: File): RecycleBinContent? {
        val root = file.toPath().root ?: return null

        return Memory(INFO_BYTES.toLong()).use { info ->
            info.clear()
            info.setInt(0L, INFO_BYTES)

            val answer = NativeLibrary
                .getInstance(LIBRARY)
                .getFunction(QUERY)
                .invokeInt(arrayOf(WString(root.toString()), info))

            if (answer == SUCCESS) {
                RecycleBinContent(info.getLong(ENTRIES_OFFSET), info.getLong(BYTES_OFFSET))
            } else {
                null
            }
        }
    }
}
