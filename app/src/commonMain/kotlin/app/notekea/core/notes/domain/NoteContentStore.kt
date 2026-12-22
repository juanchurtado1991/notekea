package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

interface NoteContentStore {
    /**
     * Exactly as stored (line endings and byte order mark included); [NotesError.Unreadable] when not UTF-8, as writing
     * other bytes back would corrupt them.
     */
    suspend fun readText(vaultPath: String, path: RelativePath): Outcome<String, NotesError>

    /** Null when it cannot be read. */
    suspend fun read(vaultPath: String, path: RelativePath): String?

    /**
     * [write], only while the file still holds [expected], no other write of this store coming between the check and
     * the write; [NotesError.ChangedOnDisk] when it holds something else.
     */
    suspend fun replace(
        vaultPath: String,
        path: RelativePath,
        expected: String,
        content: String
    ): Outcome<Unit, NotesError>

    /** Replaces the text in one step, so a crash leaves either the old or the new text, never a mix. */
    suspend fun write(
        vaultPath: String,
        path: RelativePath,
        content: String
    ): Outcome<Unit, NotesError>
}
