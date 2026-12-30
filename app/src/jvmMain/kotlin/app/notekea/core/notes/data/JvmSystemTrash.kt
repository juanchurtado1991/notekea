package app.notekea.core.notes.data

import app.notekea.core.platform.data.temporaryName
import app.notekea.core.platform.domain.OperatingSystem
import java.awt.Desktop
import java.io.File
import java.io.IOException

class JvmSystemTrash(
    private val operatingSystem: OperatingSystem,
    private val runCommand: (List<String>) -> Int?,
    private val askDesktop: (File) -> Boolean = ::moveWithDesktop,
    private val entriesInBin: (File) -> Long? = WindowsRecycleBin::entriesFor
) {
    /** Whether the entry is now in the system's trash; when not, it is still where it was. */
    fun moveToTrash(absolutePath: String): Boolean = when (operatingSystem) {
        OperatingSystem.LINUX -> {
            // "--" ends the options, so a name starting with "-" is not read as one.
            runCommand(listOf(GIO, GIO_TRASH, END_OF_OPTIONS, absolutePath)) ==
                SUCCESS
        }

        OperatingSystem.MACOS -> {
            askDesktop(File(absolutePath))
        }

        OperatingSystem.WINDOWS -> {
            moveToBin(File(absolutePath))
        }
    }

    // Windows deletes for good, and says it worked, what its bin cannot take (no bin on the drive, too large, bin turned
    // off). So a spare is kept until the bin holds one entry more.
    private fun moveToBin(entry: File): Boolean {
        val before = entriesInBin(entry) ?: return false
        val spare = entry.resolveSibling(temporaryName())

        val isCopied = isDone { entry.copyRecursively(spare) }
        if (isCopied) askDesktop(entry)

        val isInBin =
            isCopied && !entry.exists() && (entriesInBin(entry) ?: before) > before
        val isSpareNeeded =
            isCopied && !isInBin && !isDone { putBack(spare, entry) }
        if (!isSpareNeeded) spare.deleteRecursively()
        return isInBin
    }

    // What is still there stays: a folder may have been deleted in part.
    private fun putBack(spare: File, entry: File) {
        spare.copyRecursively(entry) { _, exception ->
            if (exception is FileAlreadyExistsException) OnErrorAction.SKIP else throw exception
        }
    }

    private fun isDone(copy: () -> Unit): Boolean = try {
        copy()
        true
    } catch (_: IOException) {
        false
    }

    companion object {
        private const val END_OF_OPTIONS = "--"
        private const val GIO = "gio"
        private const val GIO_TRASH = "trash"
        private const val SUCCESS = 0
    }
}

private fun moveWithDesktop(file: File): Boolean = try {
    val canUseTrash = Desktop.isDesktopSupported() &&
        Desktop.getDesktop().isSupported(Desktop.Action.MOVE_TO_TRASH)

    canUseTrash && Desktop.getDesktop().moveToTrash(file)
} catch (_: SecurityException) {
    false
} catch (_: IllegalArgumentException) {
    false
} catch (_: UnsupportedOperationException) {
    false
}
