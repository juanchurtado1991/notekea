package app.notekea.core.notes.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError

interface NoteContentStore {
    /** Exact bytes, BOM and line endings; non-UTF-8 is NotesError.Unreadable, as rewriting would corrupt it. */
    suspend fun readText(vaultPath: String, path: RelativePath): Outcome<String, NotesError>

    suspend fun read(vaultPath: String, path: RelativePath): String?

    suspend fun replace(
        vaultPath: String,
        path: RelativePath,
        expected: String,
        content: String
    ): Outcome<Unit, NotesError>

    /** Atomic: a crash leaves either the old or the new text. */
    suspend fun write(
        vaultPath: String,
        path: RelativePath,
        content: String
    ): Outcome<Unit, NotesError>
}
