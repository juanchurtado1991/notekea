package app.notekea.core.web.domain

import app.notekea.core.domain.Outcome

/** Only the [query] shown to the user and the country are sent, never the notes' text. */
fun interface WebSearchProvider {
    suspend fun search(query: String, country: String?): Outcome<List<WebResult>, WebSearchProblem>
}
