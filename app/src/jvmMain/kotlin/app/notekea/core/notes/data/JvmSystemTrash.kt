package app.notekea.core.notes.data

import app.notekea.core.platform.data.runCommand
import app.notekea.core.platform.domain.OperatingSystem
import java.awt.Desktop
import java.io.File

class JvmSystemTrash(private val operatingSystem: OperatingSystem, private val runCommand: (List<String>) -> Int?) {
    fun moveToTrash(absolutePath: String): Boolean = when (operatingSystem) {
        OperatingSystem.LINUX -> {
            // "--" ends the options, so a name starting with "-" is not read as one.
            runCommand(listOf(GIO, GIO_TRASH, END_OF_OPTIONS, absolutePath)) ==
                SUCCESS
        }

        OperatingSystem.MACOS, OperatingSystem.WINDOWS -> {
            moveWithDesktop(File(absolutePath))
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

    companion object {
        private const val END_OF_OPTIONS = "--"
        private const val GIO = "gio"
        private const val GIO_TRASH = "trash"
        private const val SUCCESS = 0
    }
}
