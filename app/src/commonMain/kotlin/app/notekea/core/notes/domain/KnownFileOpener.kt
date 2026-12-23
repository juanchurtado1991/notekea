package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

/**
 * The app's one [FileOpener]: a file [KnownFiles] holds opens with [system], and any other, which may be a program a
 * vault brought, is only shown in the file manager by [revealer].
 */
class KnownFileOpener(
    private val system: FileOpener,
    private val revealer: FileRevealer
) : FileOpener {
    override suspend fun open(vaultPath: String, path: RelativePath): Outcome<Unit, NotesError> =
        if (KnownFiles.holds(path)) system.open(vaultPath, path) else revealer.reveal(vaultPath, path)
}
