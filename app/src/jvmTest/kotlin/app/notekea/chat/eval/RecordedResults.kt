package app.notekea.chat.eval

import app.notekea.core.common.Outcome
import app.notekea.core.web.domain.PageProblem
import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.feature.clips.domain.article.PageFetcher

/** The search's lists of results, out of the same recorded [pages] as the pages it leads to. */
internal class RecordedResults(private val pages: PageFetcher) {
    suspend fun at(url: String): Outcome<String, WebSearchProblem> = when (val page = pages.fetch(url)) {
        is Outcome.Success -> Outcome.Success(page.value.html)

        is Outcome.Failure -> Outcome.Failure(
            if (page.error == PageProblem.REFUSED) WebSearchProblem.BLOCKED else WebSearchProblem.OFFLINE
        )
    }
}
