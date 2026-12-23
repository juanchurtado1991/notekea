package app.notekea.clips.data

import app.notekea.clips.domain.FetchedPage
import app.notekea.clips.domain.PageFetcher
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.platform.domain.LinkAddress
import app.notekea.core.web.domain.PageProblem
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.charset
import io.ktor.http.contentLength
import io.ktor.http.contentType
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * [PageFetcher] with Ktor: http and https only; every address, the first and each redirect's, is refused when it is on
 * this computer or its local network; at most [MAX_BYTES] in [TIMEOUT_MILLIS]; text only, never a file's bytes.
 */
class KtorPageFetcher(
    private val client: HttpClient,
    private val dispatchers: AppDispatchers
) : PageFetcher {

    override suspend fun fetch(url: String): Outcome<FetchedPage, PageProblem> = withContext(dispatchers.io) {
        var current = url

        repeat(1 + MAX_REDIRECTS) {
            val address = LinkAddress.encoded(current.trim()).toHttpUrlOrNull()
                ?: return@withContext Outcome.Failure(PageProblem.BAD_ADDRESS)

            refusalOf(address)?.let {
                return@withContext Outcome.Failure(it)
            }

            // Streamed, not `get`: a `get` holds the whole body in memory before the cap could be checked.
            val step = try {
                client
                    .prepareGet(urlString = address.toString()) {
                        header(HttpHeaders.UserAgent, USER_AGENT)
                    }.execute { stepOf(it, current, address) }
            } catch (exception: Exception) {
                if (exception is kotlinx.coroutines.CancellationException) throw exception
                return@withContext Outcome.Failure(errorOf(exception))
            }

            when (step) {
                is Step.Redirect -> current = step.to
                is Step.Done -> return@withContext step.outcome
            }
        }

        Outcome.Failure(PageProblem.REFUSED)
    }

    private suspend fun stepOf(response: HttpResponse, url: String, address: HttpUrl): Step {
        val status = response.status.value
        val refused = Step.Done(Outcome.Failure(PageProblem.REFUSED))

        val location = response.headers[HttpHeaders.Location]?.takeIf {
            status in REDIRECTS
        }

        if (location != null) {
            val next = address.resolve(LinkAddress.encoded(location)) ?: return refused
            return Step.Redirect(next.toString())
        }

        if (status !in OK) return refused

        // A file with no type of its own is sent as bytes, or with no type at all.
        val type = response.contentType()?.withoutParameters()?.takeUnless { it in UNTYPED }
        val notArticle = Step.Done(Outcome.Failure(PageProblem.NOT_ARTICLE))
        if (type != null && !isText(type)) return notArticle

        val html = PageBody.read(
            response.bodyAsChannel(),
            declaredLength = response.contentLength(),
            declaredCharset = response.charset(),
            maxBytes = MAX_BYTES
        )

        // Its bytes tell a file sent as text, whatever type it was given.
        if (html?.contains(NUL) == true) return notArticle

        val outcome = html?.let {
            Outcome.Success(
                FetchedPage(url, it)
            )
        } ?: Outcome.Failure(PageProblem.TOO_LARGE)

        return Step.Done(outcome)
    }

    private fun isText(type: ContentType): Boolean {
        val format = type.contentSubtype.substringAfterLast(FORMAT_MARK).lowercase()
        val isApplication = type.contentType.equals(ContentType.Application.TYPE, true)
        return type.match(ContentType.Text.Any) || (isApplication && format in TEXT_FORMATS)
    }

    // Why [address], http or https, may not be fetched: its host is not on the internet.
    private fun refusalOf(address: HttpUrl): PageProblem? {
        val addresses = try {
            InetAddress.getAllByName(address.host).toList()
        } catch (_: UnknownHostException) {
            return PageProblem.OFFLINE
        }

        val isLocal = addresses.any { LocalRefusingDns.isLocal(it) }

        return if (isLocal) PageProblem.LOCAL_ADDRESS else null
    }

    private fun errorOf(exception: Exception): PageProblem {
        val isLocal = generateSequence<Throwable>(exception) { it.cause }.any {
            it is LocalRefusingDns.Refused
        }

        if (isLocal) return PageProblem.LOCAL_ADDRESS

        return when (exception) {
            is HttpRequestTimeoutException,
            is ConnectTimeoutException,
            is SocketTimeoutException -> {
                PageProblem.TOO_SLOW
            }

            else -> {
                PageProblem.OFFLINE
            }
        }
    }

    // What one request leads to: the next address of a redirect, or the fetch's outcome.
    private sealed interface Step {
        data class Redirect(val to: String) : Step

        data class Done(val outcome: Outcome<FetchedPage, PageProblem>) : Step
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

        private const val NUL = '\u0000'

        // `application/xhtml+xml` is XML, `application/ld+json` JSON.
        private const val FORMAT_MARK = '+'
        private val TEXT_FORMATS = setOf("xml", "json")
        private val UNTYPED = setOf(ContentType.Application.OctetStream, ContentType("binary", "octet-stream"))
        private const val USER_AGENT = "Notekea (web clip)"
        private const val MAX_REDIRECTS = 5

        // A news page weighs 4 MB with its scripts (CNN's).
        private const val MAX_BYTES = 10 * 1024 * 1024
        private const val TIMEOUT_MILLIS = 20_000L
        private const val CONNECT_MILLIS = 10_000L
        private val OK = 200..299
        private val REDIRECTS = setOf(301, 302, 303, 307, 308)
    }
}
