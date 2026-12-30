package app.notekea.editor.domain

import app.notekea.core.notes.domain.RelativePath

class FakeNoteTimesReader : NoteTimesReader {
    val times = mutableMapOf<RelativePath, NoteTimes>()

    override suspend fun times(vaultPath: String, path: RelativePath): NoteTimes = times[path] ?: NoteTimes(null, null)
}
