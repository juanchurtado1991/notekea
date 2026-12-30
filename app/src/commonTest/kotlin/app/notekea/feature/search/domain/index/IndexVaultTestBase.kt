package app.notekea.feature.search.domain.index

import app.notekea.core.common.files.RelativePath
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.index.FakeVectorIndex
import app.notekea.core.notes.domain.index.VectorIndex
import app.notekea.core.notes.domain.text.NoteSections
import app.notekea.core.notes.domain.text.OutlineFinder
import kotlin.time.Instant

abstract class IndexVaultTestBase {
    protected val contents = FakeNoteContentStore()
    protected val embedder = FakeTextEmbedder()
    protected val index = FakeVectorIndex()
    protected val states = FakeIndexStateStore()
    protected val shortEmbedder = FakeTextEmbedder(maxTokens = SHORT_LIMIT)
    protected val indexVault = indexVault(embedder)

    protected fun indexVault(embedder: FakeTextEmbedder, vectorIndex: VectorIndex = index) = IndexVaultUseCase(
        PlanIndexUseCase(),
        ChunkNoteUseCase(NoteSections(OutlineFinder())),
        contents,
        embedder,
        vectorIndex,
        states
    )

    protected fun write(
        vararg notes: Pair<RelativePath, String>,
        size: Long = 1
    ): List<NoteFile> = notes.map { (path, text) ->
        contents.texts[path] = text
        NoteFile(path, size, DATE)
    }

    protected fun touched(file: NoteFile) = file.copy(modifiedAt = Instant.parse("2026-11-03T11:00:00Z"))

    protected companion object {
        const val VAULT = "/home/ana/Notes"

        const val SHORT_LIMIT = 10
        val DATE = Instant.parse("2026-11-03T10:00:00Z")
        val AREPAS = RelativePath("Recipes/Arepas.md")
        val DUNE = RelativePath("Books/Dune.md")
        val LISBON = RelativePath("Trips/Lisbon.md")
        val LONG = RelativePath("Long.md")
        val HUGE = RelativePath("Huge export.md")
        val LOCKED = RelativePath("Locked.md")
    }
}
