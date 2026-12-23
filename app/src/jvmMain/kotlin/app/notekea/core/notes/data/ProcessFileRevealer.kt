package app.notekea.core.notes.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.FileRevealer
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.platform.domain.OperatingSystem
import kotlinx.coroutines.withContext
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.exists
import kotlin.io.path.isDirectory

/**
 * [FileRevealer] with each system's own command: `open -R` on macOS, `explorer /select,` on Windows (which exits with 1
 * even when it worked, so starting it counts as success) and on Linux the `FileManager1.ShowItems` D-Bus call, or
 * `xdg-open` on the containing folder. An entry that no longer exists is reported instead.
 */
class ProcessFileRevealer(
    private val operatingSystem: OperatingSystem,
    private val runCommand: (List<String>) -> Int?,
    private val dispatchers: AppDispatchers
) : FileRevealer {
    override suspend fun reveal(
        vaultPath: String,
        path: RelativePath
    ): Outcome<Unit, NotesError> = withContext(dispatchers.io) {
        val entry = if (path.isRoot) Path(vaultPath) else Path(vaultPath, path.value)

        if (!entry.exists()) {
            return@withContext Outcome.Failure(
                missingError(vaultPath, path)
            )
        }

        val isRevealed = when (operatingSystem) {
            OperatingSystem.LINUX -> {
                revealOnLinux(entry)
            }

            OperatingSystem.MACOS -> {
                runCommand(listOf(OPEN, OPEN_REVEAL, entry.toString())) ==
                    SUCCESS
            }

            OperatingSystem.WINDOWS -> {
                runCommand(
                    listOf(
                        EXPLORER,
                        EXPLORER_SELECT + entry.toString()
                    )
                ) != null
            }
        }

        if (isRevealed) {
            Outcome.Success(Unit)
        } else {
            Outcome.Failure(NotesError.RevealFailed(path.value))
        }
    }

    /** The vault itself when its folder is gone (moved or renamed while open), otherwise the entry. */
    private fun missingError(
        vaultPath: String,
        path: RelativePath
    ): NotesError = if (Path(vaultPath).isDirectory()) {
        NotesError.EntryMissing(path.value)
    } else {
        NotesError.VaultMissing(vaultPath)
    }

    private fun revealOnLinux(entry: Path): Boolean {
        val showItems = listOf(
            DBUS_SEND,
            DBUS_SESSION,
            DBUS_DESTINATION,
            DBUS_PRINT_REPLY,
            DBUS_OBJECT_PATH,
            DBUS_SHOW_ITEMS,
            // dbus-send splits array items on commas, so a comma in a file name must stay escaped.
            DBUS_URIS_PREFIX + entry.toUri().toString().replace(
                COMMA,
                ESCAPED_COMMA
            ),
            DBUS_STARTUP_ID
        )

        val folder = (entry.parent ?: entry).toString()

        return runCommand(showItems) == SUCCESS || runCommand(listOf(XDG_OPEN, folder)) == SUCCESS
    }

    companion object {
        private const val COMMA = ","
        private const val DBUS_DESTINATION = "--dest=org.freedesktop.FileManager1"
        private const val DBUS_OBJECT_PATH = "/org/freedesktop/FileManager1"

        // A method call that waits for its answer: without it, dbus-send succeeds with no file manager there.
        private const val DBUS_PRINT_REPLY = "--print-reply"
        private const val DBUS_SEND = "dbus-send"
        private const val DBUS_SESSION = "--session"
        private const val DBUS_SHOW_ITEMS = "org.freedesktop.FileManager1.ShowItems"
        private const val DBUS_STARTUP_ID = "string:"
        private const val DBUS_URIS_PREFIX = "array:string:"
        private const val ESCAPED_COMMA = "%2C"
        private const val EXPLORER = "explorer.exe"
        private const val EXPLORER_SELECT = "/select,"
        private const val OPEN = "open"
        private const val OPEN_REVEAL = "-R"
        private const val SUCCESS = 0
        private const val XDG_OPEN = "xdg-open"
    }
}
