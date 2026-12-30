package app.notekea.feature.clips.domain.section

import app.notekea.core.embedding.domain.EmbeddingError
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.feature.clips.domain.article.PageFetcher

internal fun findSectionWith(fetcher: PageFetcher) = FindSectionUseCase(
    fetcher,
    SectionRanker(FakeTextEmbedder().apply { failure = EmbeddingError.EngineFailed })
)
