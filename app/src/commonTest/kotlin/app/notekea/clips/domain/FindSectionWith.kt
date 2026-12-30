package app.notekea.clips.domain

import app.notekea.core.embedding.domain.EmbeddingError
import app.notekea.core.embedding.domain.FakeTextEmbedder

internal fun findSectionWith(fetcher: PageFetcher) = FindSectionUseCase(
    fetcher,
    SectionRanker(FakeTextEmbedder().apply { failure = EmbeddingError.EngineFailed })
)
