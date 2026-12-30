package app.notekea.clips.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.web.domain.PageProblem

/**
 * Implementations allow only http and https, never local or network-local addresses, check each redirect, and limit
 * size and time.
 */
fun interface PageFetcher {
    suspend fun fetch(url: String): Outcome<FetchedPage, PageProblem>
}
