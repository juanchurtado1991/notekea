package app.notekea.feature.tree.domain.watch

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NoteMetadata

class FakeNoteMetadataReader : NoteMetadataReader {
    val metadata = mutableMapOf<RelativePath, NoteMetadata?>()
    val reads = mutableListOf<RelativePath>()

    override suspend fun read(vaultPath: String, path: RelativePath): NoteMetadata? {
        reads += path
        return if (path in metadata) metadata[path] else NoteMetadata.NONE
    }
}
