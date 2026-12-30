package app.notekea.feature.editor.domain.note

import app.notekea.core.common.files.RelativePath

interface NoteTimesReader {
    suspend fun times(vaultPath: String, path: RelativePath): NoteTimes
}
