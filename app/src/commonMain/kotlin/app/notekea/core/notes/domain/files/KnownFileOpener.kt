package app.notekea.core.notes.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError

/** An unknown file may be a program, so it is only shown in the file manager. */
class KnownFileOpener(private val system: FileOpener, private val revealer: FileRevealer) : FileOpener {
    override suspend fun open(vaultPath: String, path: RelativePath): Outcome<Unit, NotesError> =
        if (KnownFiles.holds(path)) system.open(vaultPath, path) else revealer.reveal(vaultPath, path)
}
