package app.notekea.clips.domain

import app.notekea.core.domain.Outcome

/**
 * Downloads a web page the user named: only http and https, never an address on this computer or its local network,
 * each redirect checked the same way, with size and time limits.
 */
fun interface PageFetcher {
    suspend fun fetch(url: String): Outcome<FetchedPage, ClipError>
}
