package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

/** An unknown file may be a program, so it is only shown in the file manager. */
class KnownFileOpener(private val system: FileOpener, private val revealer: FileRevealer) : FileOpener {
    override suspend fun open(vaultPath: String, path: RelativePath): Outcome<Unit, NotesError> =
        if (KnownFiles.holds(path)) system.open(vaultPath, path) else revealer.reveal(vaultPath, path)
}
