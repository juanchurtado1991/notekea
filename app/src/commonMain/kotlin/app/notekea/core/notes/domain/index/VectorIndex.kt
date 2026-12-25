package app.notekea.core.notes.domain.index

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath

/**
 * A vault's chunk vectors, searched by meaning and by keywords (BM25), rankings merged. Stored in app data, never in
 * the vault; each change is on disk when the call returns, so an interrupted run resumes.
 */
interface VectorIndex {
    /** Replaces [note]'s chunks, one vector each, in order. */
    suspend fun put(
        vaultPath: String,
        note: RelativePath,
        chunks: List<NoteChunk>,
        vectors: List<FloatArray>
    ): Outcome<Unit, IndexError>

    /** The vector of each chunk [note] has, by the chunk's index; empty when it has none. */
    suspend fun vectorsOf(vaultPath: String, note: RelativePath): Outcome<Map<Int, FloatArray>, IndexError>

    suspend fun remove(vaultPath: String, note: RelativePath): Outcome<Unit, IndexError>

    suspend fun clear(vaultPath: String): Outcome<Unit, IndexError>

    /** By [vector] alone, best first. */
    suspend fun nearest(
        vaultPath: String,
        vector: FloatArray,
        limit: Int
    ): Outcome<List<SearchHit>, IndexError>

    /** By [text] and [vector] together, best first, among the notes in [only], or all when null. */
    suspend fun search(
        vaultPath: String,
        text: String,
        vector: FloatArray,
        limit: Int,
        only: Set<RelativePath>?
    ): Outcome<List<SearchHit>, IndexError>
}
