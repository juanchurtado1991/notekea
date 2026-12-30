package app.notekea.tree.domain

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

interface NoteMetadataCache {
    suspend fun read(vaultPath: String): List<NoteEntry>

    suspend fun update(vaultPath: String, upserted: List<NoteEntry>, removed: List<RelativePath>)
}
