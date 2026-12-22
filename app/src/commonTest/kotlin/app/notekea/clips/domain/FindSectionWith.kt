package app.notekea.clips.domain

import app.notekea.core.embedding.domain.EmbeddingError
import app.notekea.core.embedding.domain.FakeTextEmbedder

/** [FindSectionUseCase] with no model to rank the pages by, which stay in the site's order. */
internal fun findSectionWith(fetcher: PageFetcher) = FindSectionUseCase(
    fetcher,
    SectionRanker(FakeTextEmbedder().apply { failure = EmbeddingError.EngineFailed })
)
