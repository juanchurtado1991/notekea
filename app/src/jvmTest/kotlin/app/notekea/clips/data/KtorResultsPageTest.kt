package app.notekea.clips.data

import app.notekea.clips.data.browser.StandInSite
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.web.domain.WebSearchProblem
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The list of a search, from a real server; the app's own client asks nothing of this computer. */
class KtorResultsPageTest {
    private val site = StandInSite(
        mapOf(
            "/list" to StandInSite.Page("<p>Müsli und Käse</p>"),
            "/large" to StandInSite.Page("x".repeat(10 * 1024 * 1024 + 1)),
            "/cut" to StandInSite.Page("half", missingBytes = 100)
        )
    )

    private val open = HttpClient(OkHttp)
    private val guarded = KtorResultsPage.client()

    @AfterTest
    fun tearDown() {
        listOf(open, guarded, site).forEach { it.close() }
    }

    private fun at(path: String, client: HttpClient = open, host: String = "127.0.0.1") = runBlocking {
        KtorResultsPage(client, JvmAppDispatchers()).at("http://$host:${site.port}$path")
    }

    @Test
    fun `a list is given whole, and a refused, too large or cut one as its problem`() {
        assertEquals(
            listOf(
                Outcome.Success("<p>Müsli und Käse</p>"),
                Outcome.Failure(WebSearchProblem.BLOCKED),
                Outcome.Failure(WebSearchProblem.OFFLINE),
                Outcome.Failure(WebSearchProblem.OFFLINE)
            ),
            listOf(at("/list"), at("/none"), at("/large"), at("/cut"))
        )
    }

    @Test
    fun `a name that leads to this computer is never asked`() {
        val answer = at("/list", guarded, "localhost")

        assertEquals<Any>(
            listOf(Outcome.Failure(WebSearchProblem.OFFLINE), emptyList<String>()),
            listOf(answer, site.asked.toList())
        )
    }
}
