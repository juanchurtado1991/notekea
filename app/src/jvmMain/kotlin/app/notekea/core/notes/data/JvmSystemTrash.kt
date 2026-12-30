package app.notekea.core.notes.data

import app.notekea.core.platform.domain.OperatingSystem
import java.awt.Desktop
import java.io.File

class JvmSystemTrash(
    private val operatingSystem: OperatingSystem,
    private val runCommand: (List<String>) -> Int?,
    private val askDesktop: (File) -> Boolean = ::moveWithDesktop
) {
    /** Whether the entry is now in the system's trash. Windows also says so of what it erased. */
    fun moveToTrash(absolutePath: String): Boolean = when (operatingSystem) {
        OperatingSystem.LINUX -> trashWithGio(absolutePath)
        OperatingSystem.MACOS, OperatingSystem.WINDOWS -> askDesktop(File(absolutePath))
    }

    // "--" ends the options, so a name starting with "-" is not read as one. With no answer in time the entry may have
    // been taken all the same: one that is gone is in the trash.
    private fun trashWithGio(absolutePath: String): Boolean {
        val entry = File(absolutePath)
        val wasThere = entry.exists()
        val answer = runCommand(listOf(GIO, GIO_TRASH, END_OF_OPTIONS, absolutePath))
        return answer == SUCCESS || (answer == null && wasThere && !entry.exists())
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
