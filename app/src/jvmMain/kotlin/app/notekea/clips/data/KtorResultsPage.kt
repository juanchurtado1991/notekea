package app.notekea.clips.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.web.domain.WebSearchProblem
import co.touchlab.kermit.Logger
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.charset
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * The list a search service answers with, asked for with Ktor. It is no page to read: those are the browser's alone.
 */
internal class KtorResultsPage(
    private val client: HttpClient,
    private val dispatchers: AppDispatchers
) {
    private val logger = Logger.withTag(LOG_TAG)

    suspend fun at(url: String): Outcome<String, WebSearchProblem> = withContext(dispatchers.io) {
        try {
            client
                .prepareGet(urlString = url) {
                    header(HttpHeaders.UserAgent, USER_AGENT)
                }.execute(::textOf)
        } catch (exception: IOException) {
            logger.w { "A search was not answered: ${exception::class.simpleName}" }
            Outcome.Failure(WebSearchProblem.OFFLINE)
        }
    }

    // Streamed, not `get`: a `get` holds the whole body in memory before the cap could be checked.
    private suspend fun textOf(response: HttpResponse): Outcome<String, WebSearchProblem> {
        if (!response.status.isSuccess()) return Outcome.Failure(WebSearchProblem.BLOCKED)

        val text = PageBody.read(
            response.bodyAsChannel(),
            MAX_BYTES,
            response.contentLength(),
            response.charset()
        )

        return text?.let { Outcome.Success(it) } ?: Outcome.Failure(WebSearchProblem.OFFLINE)
    }

    companion object {
        /** The client it is made for: no address on this computer or its network, no redirect followed. */
        fun client(): HttpClient = HttpClient(OkHttp) {
            engine {
                config { dns(LocalRefusingDns()) }
            }

            expectSuccess = false
            followRedirects = false

            install(HttpTimeout) {
                requestTimeoutMillis = TIMEOUT_MILLIS
                connectTimeoutMillis = CONNECT_MILLIS
            }
        }

        private const val LOG_TAG = "KtorResultsPage"
        private const val USER_AGENT = "Notekea (web clip)"
        private const val MAX_BYTES = 10 * 1024 * 1024
        private const val TIMEOUT_MILLIS = 20_000L
        private const val CONNECT_MILLIS = 10_000L
    }
}
