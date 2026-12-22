package app.notekea.clips.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.web.domain.PageProblem

/** Takes the article out of a page (Readability on desktop); [PageProblem.NOT_ARTICLE] when there is none. */
fun interface ArticleExtractor {
    fun extract(page: FetchedPage): Outcome<Article, PageProblem>
}
