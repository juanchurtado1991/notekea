package app.notekea.clips.data

import app.notekea.core.domain.Outcome
import app.notekea.core.web.domain.WebResult
import app.notekea.core.web.domain.WebSearchProblem
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * DuckDuckGo's HTML results read from a recorded page with no network. Its ads, links to DuckDuckGo's own click
 * address, are never results.
 */
class DuckDuckGoSearchTest {
    private val asked = mutableListOf<String>()

    private val page =
        """
        <div class="result"><a class="result__a"
          href="//duckduckgo.com/l/?uddg=https%3A%2F%2Fwww.fao.org%2Ftomato&amp;rut=1">Tomato under glass</a>
          <a class="result__snippet">Water at the base, in the morning.</a></div>
        <div class="result"><a class="result__a" href="javascript:void(0)">Not a page</a></div>
        <div class="result result--ad"><a class="result__a"
          href="https://duckduckgo.com/y.js?ad_domain=amazon.com.mx&amp;u3=x">Kindle, sold here</a></div>
        <div class="result"><a class="result__a"
          href="https://duckduckgo.com/y.js?ad_domain=ebay.com&amp;u3=x">An ad without its class</a></div>
        """.trimIndent()

    @Test
    fun `results are read with their address out of the redirect, the query and the region in the address`() = runTest {
        val search = DuckDuckGoSearch { url ->
            asked += url

            Outcome.Success(page)
        }

        assertEquals(
            listOf<Any>(
                Outcome.Success(
                    listOf(
                        WebResult(
                            "Tomato under glass",
                            "https://www.fao.org/tomato",
                            "Water at the base, in the morning."
                        )
                    )
                ),
                listOf("https://html.duckduckgo.com/html/?q=tomato+watering&kl=co-es")
            ),
            listOf(
                search.search("tomato watering", "CO"),
                asked
            )
        )
    }

    // DuckDuckGo's list of regions: the United Kingdom's is "uk-en", and it has none for Ecuador or Iceland.
    @Test
    fun `the region sent is DuckDuckGo's own for the country, and none for a country it has none for`() = runTest {
        val search = DuckDuckGoSearch { url ->
            asked += url

            Outcome.Success(page)
        }

        listOf("GB", "au", "EC", "IS").forEach { search.search("kettle", it) }

        assertEquals(
            listOf("&kl=uk-en", "&kl=au-en", "", ""),
            asked.map { it.substringAfter("?q=kettle") }
        )
    }

    @Test
    fun `a refusal is a block, and a page with no results is nothing found`() = runTest {
        val refused = DuckDuckGoSearch { Outcome.Failure(WebSearchProblem.BLOCKED) }

        val empty = DuckDuckGoSearch {
            Outcome.Success("<div class=\"no-results\">No results.</div>")
        }

        assertEquals(
            listOf<Any>(
                Outcome.Failure(WebSearchProblem.BLOCKED),
                Outcome.Failure(WebSearchProblem.NOTHING_FOUND)
            ),
            listOf(
                refused.search("x", null),
                empty.search("x", null)
            )
        )
    }

    // The bug hunt of 2026-11-17 (E6): a rate-limited search gets HTTP 202 with a challenge page and no results, which
    // was told as nothing found.
    @Test
    fun `a challenge page for bots is a block, and DuckDuckGo's own no results is nothing found`() = runTest {
        val challenge =
            """
            <form id="challenge-form" action="//duckduckgo.com/anomaly.js?cc=botnet">
            <div class="anomaly-modal__title">Unfortunately, bots use DuckDuckGo too.</div></form>
            """.trimIndent()

        val none = "<div class=\"no-results\">No results.</div>"

        val outcomes = listOf(challenge, none).map { html ->
            val search = DuckDuckGoSearch {
                Outcome.Success(html)
            }

            search.search("x", null)
        }

        assertEquals(
            listOf<Any>(
                Outcome.Failure(WebSearchProblem.BLOCKED),
                Outcome.Failure(WebSearchProblem.NOTHING_FOUND)
            ),
            outcomes
        )
    }

    // A page of no results was a block only by the words of its challenge: any other was told as nothing on the web.
    @Test
    fun `a page that gives no results and does not say there are none could not be read`() = runTest {
        val redrawn = "<div class=\"r2\"><a href=\"https://fao.org\">Tomato</a></div>"
        val search = DuckDuckGoSearch { Outcome.Success(redrawn) }

        assertEquals<Any>(Outcome.Failure(WebSearchProblem.BLOCKED), search.search("tomato", null))
    }
}
