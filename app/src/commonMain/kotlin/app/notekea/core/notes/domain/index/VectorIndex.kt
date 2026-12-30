package app.notekea.core.notes.domain.index

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath

interface VectorIndex {
    suspend fun put(
        vaultPath: String,
        note: RelativePath,
        chunks: List<NoteChunk>,
        vectors: List<FloatArray>
    ): Outcome<Unit, IndexError>

    suspend fun vectorsOf(vaultPath: String, note: RelativePath): Outcome<Map<Int, FloatArray>, IndexError>

    suspend fun remove(vaultPath: String, note: RelativePath): Outcome<Unit, IndexError>

    suspend fun clear(vaultPath: String): Outcome<Unit, IndexError>

    suspend fun nearest(
        vaultPath: String,
        vector: FloatArray,
        limit: Int
    ): Outcome<List<SearchHit>, IndexError>

    suspend fun search(
        vaultPath: String,
        text: String,
        vector: FloatArray,
        limit: Int,
        only: Set<RelativePath>?
    ): Outcome<List<SearchHit>, IndexError>
}
