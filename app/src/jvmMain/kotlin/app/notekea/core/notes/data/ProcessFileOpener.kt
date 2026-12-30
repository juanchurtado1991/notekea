package app.notekea.core.notes.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.FileOpener
import app.notekea.core.platform.data.runCommand
import app.notekea.core.platform.domain.OperatingSystem
import kotlin.io.path.Path
import kotlin.io.path.exists
import kotlinx.coroutines.withContext

class ProcessFileOpener(
    private val operatingSystem: OperatingSystem,
    private val runCommand: (List<String>) -> Int?,
    private val dispatchers: AppDispatchers
) : FileOpener {
    override suspend fun open(
        vaultPath: String,
        path: RelativePath
    ): Outcome<Unit, NotesError> = withContext(dispatchers.io) {
        val file = Path(vaultPath, path.value)

        if (!file.exists()) {
            return@withContext Outcome.Failure(NotesError.EntryMissing(path.value))
        }

        val command = when (operatingSystem) {
            OperatingSystem.LINUX -> listOf(XDG_OPEN, file.toString())

            OperatingSystem.MACOS -> listOf(OPEN, file.toString())

            // Never through cmd: a file named "a & calc.exe" would run what its name says.
            OperatingSystem.WINDOWS -> listOf(RUNDLL, FILE_HANDLER, file.toString())
        }

        if (runCommand(command) == SUCCESS) {
            Outcome.Success(Unit)
        } else {
            Outcome.Failure(NotesError.OpenFailed(path.value))
        }
    }

    companion object {
        private const val OPEN = "open"

        private const val RUNDLL = "rundll32"
        private const val FILE_HANDLER = "url.dll,FileProtocolHandler"
        private const val SUCCESS = 0
        private const val XDG_OPEN = "xdg-open"
    }
}
