package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.UrlsNamed
import app.notekea.core.domain.markdown.WebAddress
import app.notekea.core.notes.domain.links.percentDecoded
import app.notekea.core.web.domain.WebHost

/** A web page a turn read, with the [text] read; a note written from it cites the page by its [address]. */
data class ReadPage(
    val address: String,
    val text: String
) {
    /** The page's title: what its text begins with. */
    val title: String get() = text.substringBefore('\n')

    /** The site it is on, as a note names it: "ecojardinmagico.com" of https://www.ecojardinmagico.com/17-plantas. */
    val host: String get() = WebHost.of(address)

    /** The page as a text cites it. */
    val link: String get() = "[$host]($address)"

    /** The page by its address alone: once a note is written from it, its text is not kept with the card. */
    fun named(): ReadPage = copy(text = "")

    companion object {
        /** Whether [source], a name a note is written from, is a web address: "https://es.wikipedia.org/wiki/Arepa". */
        fun isAddress(source: String): Boolean = UrlsNamed.writtenIn(source).isNotEmpty()

        /**
         * The page [address] leads to, to compare two of them however each is written: without the place in the page
         * ("#History"), its last "/", its case, or its letters written as codes ("T%C3%BAnel" is "Túnel").
         */
        fun pageOf(address: String): String = percentDecoded(WebAddress.withoutFragment(address))
            .trimEnd('/')
            .lowercase()

        /** The pages the addresses of [text] lead to, each as [pageOf] writes it. */
        fun pagesIn(text: String): Set<String> = WebAddress.writtenIn(text).map { pageOf(it) }.toSet()
    }
}
