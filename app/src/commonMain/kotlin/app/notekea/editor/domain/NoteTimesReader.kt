package app.notekea.editor.domain

import app.notekea.core.notes.domain.RelativePath

interface NoteTimesReader {
    suspend fun times(vaultPath: String, path: RelativePath): NoteTimes
}
