package app.notekea.core.notes.domain.index

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.text.NoteSections
import app.notekea.core.notes.domain.text.OutlineFinder
import app.notekea.feature.search.domain.index.FakeIndexStateStore
import app.notekea.feature.search.domain.index.IndexVaultUseCase
import app.notekea.feature.search.domain.index.PlanIndexUseCase
import kotlin.time.Instant
import kotlinx.coroutines.flow.last

suspend fun FakeVectorIndex.putBody(embedder: FakeTextEmbedder, path: RelativePath, body: String) {
    val chunk = NoteChunk(path, 0, emptyList(), body.indices, body, 8)
    val vector = (embedder.embed(listOf(body)) as Outcome.Success).value.single()
    put(VAULT, path, listOf(chunk), listOf(vector))
}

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
