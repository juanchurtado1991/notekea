package app.notekea.chat.domain.sources

/** Where a web search is made: the ISO [code] of the country, and the person's own [words] it was read from. */
data class SearchPlace(val code: String, val words: String)
