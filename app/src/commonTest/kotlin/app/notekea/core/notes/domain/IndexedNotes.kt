package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.index.NoteChunk
import app.notekea.search.domain.FakeIndexStateStore
import app.notekea.search.domain.IndexVaultUseCase
import app.notekea.search.domain.PlanIndexUseCase
import kotlinx.coroutines.flow.last
import kotlin.time.Instant

/** Puts [body] in the index as the only chunk of the note at [path]. */
suspend fun FakeVectorIndex.putBody(embedder: FakeTextEmbedder, path: RelativePath, body: String) {
    val chunk = NoteChunk(path, 0, emptyList(), body.indices, body, 8)
    val vector = (embedder.embed(listOf(body)) as Outcome.Success).value.single()
    put(VAULT, path, listOf(chunk), listOf(vector))
}

/** Writes [notes] to [contents] and indexes them as the app does, chunked by their headings. */
suspend fun FakeVectorIndex.indexNotes(
    contents: FakeNoteContentStore,
    embedder: FakeTextEmbedder,
    vararg notes: Pair<RelativePath, String>
) {
    val files = notes.map { (path, text) ->
        contents.texts[path] = text
        NoteFile(path, text.length.toLong(), Instant.parse("2026-11-03T10:00:00Z"))
    }

    IndexVaultUseCase(
        PlanIndexUseCase(),
        ChunkNoteUseCase(NoteSections(OutlineFinder())),
        contents,
        embedder,
        this,
        FakeIndexStateStore()
    )(VAULT, files).last()
}
