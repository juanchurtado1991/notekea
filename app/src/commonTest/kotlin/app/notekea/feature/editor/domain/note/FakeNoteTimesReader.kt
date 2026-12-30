package app.notekea.feature.editor.domain.note

import app.notekea.core.common.files.RelativePath

class FakeNoteTimesReader : NoteTimesReader {
    val times = mutableMapOf<RelativePath, NoteTimes>()

    override suspend fun times(vaultPath: String, path: RelativePath): NoteTimes = times[path] ?: NoteTimes(null, null)
}
