package app.notekea.clips.data

import app.notekea.clips.domain.ClipError
import app.notekea.clips.domain.PageFetcher
import app.notekea.core.domain.Outcome
import app.notekea.core.web.domain.WebResult
import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.core.web.domain.WebSearchProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.net.URLDecoder
import java.net.URLEncoder
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Web search with DuckDuckGo's HTML results (`docs/agent-web.md`, #144): nothing to set up, so it may stop working.
 * Read through [fetcher], with its limits and its refusal of the local network, one search at a time and at least
 * [PAUSE] apart; never retried when blocked.
 */
class DuckDuckGoSearch(private val fetcher: PageFetcher) : WebSearchProvider {
    private val oneAtATime = Mutex()

    // When the last search was sent, as a monotonic mark: the next waits for the pause after it.
    private var lastSent: TimeMark? = null

    override suspend fun search(
        query: String,
        country: String?
    ): Outcome<List<WebResult>, WebSearchProblem> = oneAtATime.withLock {
        lastSent?.let { sent ->
            val waited = sent.elapsedNow()
            if (waited < PAUSE) delay(PAUSE - waited)
        }

        lastSent = TimeSource.Monotonic.markNow()

        val region = REGIONS[country?.uppercase()]?.let { "&kl=$it" }.orEmpty()
        val url = "$ADDRESS?q=${URLEncoder.encode(query, Charsets.UTF_8)}$region"

        when (val fetched = fetcher.fetch(url)) {
            is Outcome.Failure -> Outcome.Failure(problemOf(fetched.error))
            is Outcome.Success -> outcomeOf(fetched.value.html)
        }
    }

    // A page with no results is either DuckDuckGo's "no results" or its challenge for bots, which a rate-limited search
    // gets (HTTP 202, its "anomaly" form): that one is a block, not nothing found.
    private fun outcomeOf(html: String): Outcome<List<WebResult>, WebSearchProblem> {
        val page = Jsoup.parse(html)
        val results = resultsOf(page)

        val saysBots = page.text().contains(BOTS_TOO, true)

        val isChallenge = page.selectFirst(CHALLENGE) != null || saysBots

        val isBlocked =
            results.isEmpty() &&
                page.selectFirst(NO_RESULTS) == null &&
                isChallenge

        return when {
            isBlocked -> Outcome.Failure(WebSearchProblem.BLOCKED)
            results.isEmpty() -> Outcome.Failure(WebSearchProblem.NOTHING_FOUND)
            else -> Outcome.Success(results.take(MOST_RESULTS))
        }
    }

    // Each result's title, its address out of DuckDuckGo's redirect, and its snippet. Ads are left out: their link is
    // DuckDuckGo's own click address, which reads as nothing.
    private fun resultsOf(page: Document): List<WebResult> = page
        .select(".result:not(.result--ad)")
        .mapNotNull { result ->
            val link = result.selectFirst("a.result__a") ?: return@mapNotNull null
            val url = addressOf(link.attr("href")) ?: return@mapNotNull null

            WebResult(
                link.text(),
                url,
                result.selectFirst(".result__snippet")?.text().orEmpty()
            )
        }

    private fun addressOf(href: String): String? {
        val wrapped = href.substringAfter("uddg=", "")

        val address = if (wrapped.isEmpty()) {
            href
        } else {
            URLDecoder.decode(wrapped.substringBefore('&'), Charsets.UTF_8)
        }

        val isPage = address.startsWith("https://") || address.startsWith("http://")

        val isOwn = address
            .substringAfter(delimiter = "://")
            .substringBefore(delimiter = '/')
            .endsWith("duckduckgo.com")

        return address.takeIf {
            isPage && !isOwn
        }
    }

    private fun problemOf(error: ClipError): WebSearchProblem = when (error) {
        is ClipError.Refused -> WebSearchProblem.BLOCKED
        else -> WebSearchProblem.OFFLINE
    }

    private companion object {
        const val ADDRESS = "https://html.duckduckgo.com/html/"
        const val MOST_RESULTS = 8
        val PAUSE = 2_500.milliseconds
        const val CHALLENGE = "[class*=anomaly], [id*=anomaly], form[action*=anomaly], #challenge-form"
        const val NO_RESULTS = ".no-results"
        const val BOTS_TOO = "bots use DuckDuckGo too"

        // DuckDuckGo's own regions (its `kl`, a country and a language: "co-es", "uk-en"), by the country's ISO
        // code. A country it has none for is searched with no region: its name in the query says where.
        val REGIONS = mapOf(
            "AR" to "ar-es",
            "AT" to "at-de",
            "AU" to "au-en",
            "BE" to "be-nl",
            "BG" to "bg-bg",
            "BR" to "br-pt",
            "CA" to "ca-en",
            "CH" to "ch-de",
            "CL" to "cl-es",
            "CN" to "cn-zh",
            "CO" to "co-es",
            "CZ" to "cz-cs",
            "DE" to "de-de",
            "DK" to "dk-da",
            "EE" to "ee-et",
            "ES" to "es-es",
            "FI" to "fi-fi",
            "FR" to "fr-fr",
            "GB" to "uk-en",
            "GR" to "gr-el",
            "HK" to "hk-tzh",
            "HR" to "hr-hr",
            "HU" to "hu-hu",
            "ID" to "id-id",
            "IE" to "ie-en",
            "IL" to "il-he",
            "IN" to "in-en",
            "IT" to "it-it",
            "JP" to "jp-jp",
            "KR" to "kr-kr",
            "LT" to "lt-lt",
            "LV" to "lv-lv",
            "MX" to "mx-es",
            "MY" to "my-ms",
            "NL" to "nl-nl",
            "NO" to "no-no",
            "NZ" to "nz-en",
            "PE" to "pe-es",
            "PH" to "ph-en",
            "PL" to "pl-pl",
            "PT" to "pt-pt",
            "RO" to "ro-ro",
            "RU" to "ru-ru",
            "SE" to "se-sv",
            "SG" to "sg-en",
            "SI" to "sl-sl",
            "SK" to "sk-sk",
            "TH" to "th-th",
            "TR" to "tr-tr",
            "TW" to "tw-tzh",
            "UA" to "ua-uk",
            "US" to "us-en",
            "VE" to "ve-es",
            "VN" to "vn-vi",
            "ZA" to "za-en"
        )
    }
}
