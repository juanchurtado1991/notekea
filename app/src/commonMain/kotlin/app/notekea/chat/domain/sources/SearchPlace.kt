package app.notekea.chat.domain.sources

/**
 * Where a web search is made: the ISO [code] of the country, and the person's own [words] it was read from. With no
 * code it is made in no region: anywhere, with no words, or with the words answered that no country was read in.
 */
data class SearchPlace(val code: String?, val words: String)
