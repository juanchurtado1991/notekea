package app.notekea.editor.domain

import app.notekea.core.notes.domain.RelativePath

interface NoteTimesReader {
    /** The note's [NoteTimes]; both null when the file cannot be read. */
    suspend fun times(vaultPath: String, path: RelativePath): NoteTimes
}
