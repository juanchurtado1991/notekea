package app.notekea.feature.clips.domain.article

import app.notekea.core.common.Outcome
import app.notekea.core.web.domain.PageProblem

fun interface ArticleExtractor {
    fun extract(page: FetchedPage): Outcome<Article, PageProblem>
}
