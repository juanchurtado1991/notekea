package app.notekea.core.web.domain

/** The browser web pages are read with, started by the first page and closed after the last. */
interface PageBrowser {
    /** Runs [block] with one browser for every page it reads, closed when it ends, fails or is cancelled. */
    suspend fun <T> kept(block: suspend () -> T): T
}
