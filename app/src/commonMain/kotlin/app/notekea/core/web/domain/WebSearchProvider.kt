package app.notekea.core.web.domain

import app.notekea.core.domain.Outcome

/**
 * A web search the chat may make: only the [query] as shown to the user and at most the [country] (an ISO code, "CO"),
 * never the notes' text.
 */
fun interface WebSearchProvider {
    suspend fun search(query: String, country: String?): Outcome<List<WebResult>, WebSearchProblem>
}
