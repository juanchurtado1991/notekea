package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.UrlsNamed

/**
 * A web page a turn read, by its [address], with the [text] read: a note written from it is written from that
 * text and cites the page by its address.
 */
data class ReadPage(
    val address: String,
    val text: String
) {
    /** The page's title: what its text begins with. */
    val title: String get() = text.substringBefore(delimiter = '\n')

    /** The site it is on, as a note names it: "ecojardinmagico.com" of https://www.ecojardinmagico.com/17-plantas. */
    val host: String get() = address
        .substringAfter(delimiter = "://")
        .substringBefore(delimiter = '/')
        .removePrefix(prefix = "www.")

    /** The page by its address alone: once a note is written from it, its text is not kept with the card. */
    fun named(): ReadPage = copy(text = "")

    companion object {
        /** Whether [source], a name a note is written from, is a web address: "https://es.wikipedia.org/wiki/Arepa". */
        fun isAddress(source: String): Boolean = UrlsNamed.writtenIn(text = source).isNotEmpty()
    }
}
