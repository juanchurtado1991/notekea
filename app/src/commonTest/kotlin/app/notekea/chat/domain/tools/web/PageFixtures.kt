package app.notekea.chat.domain.tools.web

import app.notekea.chat.domain.tools.lookup.PagePassages
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteSections
import app.notekea.core.notes.domain.OutlineFinder
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.index.VectorIndex

/** The index of the pages a turn read, over fakes unless told: found by their words, scored by [engine]. */
internal fun pagePassagesOf(
    engine: LlmEngine = FakeLlmEngine(),
    embedder: TextEmbedder = FakeTextEmbedder(),
    index: VectorIndex = FakeVectorIndex()
): PagePassages = PagePassages(
    chunkNote = ChunkNoteUseCase(noteSections = NoteSections(outlineFinder = OutlineFinder())),
    textEmbedder = embedder,
    vectorIndex = index,
    llmEngine = engine
)
