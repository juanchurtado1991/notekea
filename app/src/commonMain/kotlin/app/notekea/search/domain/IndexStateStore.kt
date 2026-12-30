package app.notekea.search.domain

import app.notekea.core.notes.domain.RelativePath

interface IndexStateStore {
    suspend fun read(vaultPath: String): List<IndexedNote>

    suspend fun save(vaultPath: String, note: IndexedNote)

    suspend fun delete(vaultPath: String, path: RelativePath)

    suspend fun clear(vaultPath: String): Boolean
}
