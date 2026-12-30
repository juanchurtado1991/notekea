package app.notekea.feature.chat.domain.tools.web

import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.index.FakeVectorIndex
import app.notekea.core.notes.domain.index.VectorIndex
import app.notekea.core.notes.domain.text.NoteSections
import app.notekea.core.notes.domain.text.OutlineFinder
import app.notekea.feature.chat.domain.tools.lookup.PagePassages

internal fun pagePassagesOf(
    engine: LlmEngine = FakeLlmEngine(),
    embedder: TextEmbedder = FakeTextEmbedder(),
    index: VectorIndex = FakeVectorIndex()
): PagePassages = PagePassages(
    ChunkNoteUseCase(NoteSections(OutlineFinder())),
    embedder,
    index,
    engine
)
