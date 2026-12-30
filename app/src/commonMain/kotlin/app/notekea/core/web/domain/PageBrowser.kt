package app.notekea.core.web.domain

interface PageBrowser {
    suspend fun <T> kept(block: suspend () -> T): T
}
