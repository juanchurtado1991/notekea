package app.notekea.feature.tree.domain.watch

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry

interface NoteMetadataCache {
    suspend fun read(vaultPath: String): List<NoteEntry>

    suspend fun update(vaultPath: String, upserted: List<NoteEntry>, removed: List<RelativePath>)
}
