package app.notekea.clips.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.web.domain.PageProblem

fun interface ArticleExtractor {
    fun extract(page: FetchedPage): Outcome<Article, PageProblem>
}
