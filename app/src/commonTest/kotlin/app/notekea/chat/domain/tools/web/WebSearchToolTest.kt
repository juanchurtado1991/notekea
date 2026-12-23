package app.notekea.chat.domain.tools.web

import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.sources.SearchPlace
import app.notekea.chat.domain.sources.SourceTrust
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.domain.Outcome
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.web.domain.WebResult
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A web search as a tool of the loop. */
class WebSearchToolTest {
    private val sent = mutableListOf<Pair<String, String?>>()

    private val tool = WebSearchTool { query, country ->
        sent += query to country

        Outcome.Success(
            listOf(
                WebResult(
                    "Tomato under glass",
                    "https://www.fao.org/tomato",
                    "Water at the base."
                )
            )
        )
    }

    // #144: the query sent is the one shown, with the turn's country and nothing else; what comes back is untrusted.
    @Test
    fun `the query shown is the query sent, in the turn's country, and the pages come back as untrusted text`() =
        runTest {
            val result = tool.run(
                ToolCall(
                    WebSearchTool.NAME,
                    mapOf(WebSearchTool.QUERY to "tomato greenhouse watering")
                ),
                ToolContext(
                    VAULT,
                    emptyList(),
                    TurnTask("look up how to water tomatoes in a greenhouse"),
                    null,
                    country = { SearchPlace("CO", "en Colombia") }
                )
            )

            assertEquals(
                listOf(
                    listOf("tomato greenhouse watering" to "CO"),
                    true
                ),
                listOf(
                    sent,
                    "fao.org" in result.forModel
                )
            )
        }

    // The developer, 2026-12-07: asked to look up Ghost Serializer, the chat waited for the pages to be approved. A
    // new site found is read when the person asked for the web, and waits only when Settings says to ask first.
    @Test
    fun `a new site found is read at once, and waits for the person only when Settings asks first`() = runTest {
        val waits = listOf(false, true).map { asksFirst ->
            val context = ToolContext(
                VAULT,
                emptyList(),
                TurnTask("busca en internet cómo regar tomates"),
                null,
                asksFirst = asksFirst
            )

            tool.run(
                ToolCall(
                    WebSearchTool.NAME,
                    mapOf(WebSearchTool.QUERY to "regar tomates")
                ),
                context
            )

            context.web.isWaiting to ("https://www.fao.org/tomato" in context.web.readable)
        }

        assertEquals(
            listOf(false to true, true to false),
            waits
        )
    }

    @Test
    fun `a site the memory only mentions waits for the person, whatever Settings says`() = runTest {
        val line = MemoryLine(MemorySection.SOURCES, "fao.org is not reliable", null)

        val context = ToolContext(
            VAULT,
            emptyList(),
            TurnTask("busca en internet cómo regar tomates"),
            null,
            trust = SourceTrust(emptyList(), listOf(line)),
            asksFirst = false
        )

        val result = tool.run(
            ToolCall(
                WebSearchTool.NAME,
                mapOf(WebSearchTool.QUERY to "regar tomates")
            ),
            context
        )

        assertEquals(
            listOf<Any>(true, emptySet<String>(), 1, false),
            listOf(
                context.web.isWaiting,
                context.web.readable,
                context.web.found.size,
                "fetch reads any of them" in result.forModel
            )
        )
    }

    // The web's evaluation, 2026-11-16: "buy soil moisture sensor" in Costa Rica's region brought shops in the
    // United States. A search for where to buy names the country; a fact, or a query that names one, is sent as is.
    @Test
    fun `a search for where to buy names the turn's country, and other searches are sent as written`() = runTest {
        val shown = listOf(
            "buy soil moisture sensor" to SearchPlace("CR", "in San José"),
            "boiling point of water at 1200 m" to SearchPlace("CR", "in San José"),
            "comprar bicicleta eléctrica en Colombia" to SearchPlace("CO", "Bogotá"),
            "Zement kaufen Österreich" to SearchPlace("AT", "Österreich"),
            "Zement kaufen" to SearchPlace("AT", "in Graz"),
            "buy a lamp" to SearchPlace(null, "Kurdistan"),
            "buy a lamp" to SearchPlace(null, "")
        ).map { (query, place) ->
            val call = ToolCall(
                WebSearchTool.NAME,
                mapOf(WebSearchTool.QUERY to query)
            )

            val context = ToolContext(
                VAULT,
                emptyList(),
                TurnTask(query),
                null,
                country = { place },
                words = SaidWords(
                    WordsQuestions.BUYING to listOf(
                        query
                            .takeIf {
                                "water" !in it
                            }.orEmpty()
                    )
                )
            )

            tool.run(call, context)
            tool.targetOf(call, context)
        }

        assertEquals(
            listOf(
                "buy soil moisture sensor Costa Rica",
                "boiling point of water at 1200 m",
                "comprar bicicleta eléctrica en Colombia",
                "Zement kaufen Österreich",
                "Zement kaufen Austria",
                "buy a lamp Kurdistan",
                "buy a lamp"
            ),
            sent.map { it.first }
        )

        assertEquals(
            sent.map { it.first },
            shown
        )
    }
}
