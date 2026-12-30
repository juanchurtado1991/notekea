package app.notekea.feature.sync.data

import app.notekea.core.platform.data.WindowsKernel
import com.sun.jna.Memory
import com.sun.jna.Pointer
import com.sun.jna.WString
import java.io.File

internal object WindowsFileIdentity {
    private const val LONG_PATH = "\\\\?\\"
    private const val READ_ATTRIBUTES = 0x80
    private const val SHARE_ALL = 7
    private const val OPEN_EXISTING = 3

    // The file itself, not what a link leads to.
    private const val AS_IT_IS = 0x02200000

    // BY_HANDLE_FILE_INFORMATION
    private const val INFORMATION_BYTES = 52L
    private const val VOLUME_AT = 28L
    private const val INDEX_HIGH_AT = 44L
    private const val INDEX_LOW_AT = 48L

    // FILE_BASIC_INFO
    private const val BASIC = 0
    private const val BASIC_BYTES = 40L
    private const val CHANGED_AT = 24L

    fun of(file: File): FileIdentity? {
        val handle = WindowsKernel.handle(
            "CreateFileW",
            WString(LONG_PATH + file.absolutePath),
            READ_ATTRIBUTES,
            SHARE_ALL,
            null,
            OPEN_EXISTING,
            AS_IT_IS,
            null
        )

        if (handle == null || handle == Pointer.createConstant(-1L)) return null

        return try {
            identityOf(handle)
        } finally {
            WindowsKernel.close(handle)
        }
    }

    private fun identityOf(handle: Pointer): FileIdentity? {
        val information = Memory(INFORMATION_BYTES)
        val basic = Memory(BASIC_BYTES)

        val isTold = WindowsKernel.isDone("GetFileInformationByHandle", handle, information) &&
            WindowsKernel.isDone("GetFileInformationByHandleEx", handle, BASIC, basic, BASIC_BYTES.toInt())

        if (!isTold) return null

        val high = information.getInt(INDEX_HIGH_AT).toLong() shl Int.SIZE_BITS
        val low = information.getInt(INDEX_LOW_AT).toUInt().toLong()
        return FileIdentity(information.getInt(VOLUME_AT).toLong(), high or low, basic.getLong(CHANGED_AT))
    }
}
