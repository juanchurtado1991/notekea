package app.notekea.feature.chat.domain.tools.web

import app.notekea.core.common.Outcome
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.web.domain.WebResult
import app.notekea.feature.chat.domain.model.SaidWords
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.sources.SearchPlace
import app.notekea.feature.chat.domain.sources.SourceTrust
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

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

    @Test
    fun `the query shown is the query sent, in the turn's country, and the pages come back as untrusted text`() =
        runTest {
            val result = tool.run(
                ToolCall(WebSearchTool.NAME, mapOf(WebSearchTool.QUERY to "tomato greenhouse watering")),
                ToolContext(
                    VAULT,
                    emptyList(),
                    TurnTask("look up how to water tomatoes in a greenhouse"),
                    null,
                    country = { SearchPlace("en Colombia", "CO") }
                )
            )

            assertEquals(
                listOf(listOf("tomato greenhouse watering" to "CO"), true),
                listOf(sent, "fao.org" in result.forModel)
            )
        }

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

            tool.run(ToolCall(WebSearchTool.NAME, mapOf(WebSearchTool.QUERY to "regar tomates")), context)

            context.web.isWaiting to ("https://www.fao.org/tomato" in context.web.readable)
        }

        assertEquals(listOf(false to true, true to false), waits)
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

        val result = tool.run(ToolCall(WebSearchTool.NAME, mapOf(WebSearchTool.QUERY to "regar tomates")), context)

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

    @Test
    fun `a search for where to buy names the turn's country, and other searches are sent as written`() = runTest {
        val shown = listOf(
            "buy soil moisture sensor" to SearchPlace("in San José", "CR"),
            "boiling point of water at 1200 m" to SearchPlace("in San José", "CR"),
            "comprar bicicleta eléctrica en Colombia" to SearchPlace("Bogotá", "CO"),
            "Zement kaufen Österreich" to SearchPlace("Österreich", "AT"),
            "Zement kaufen" to SearchPlace("in Graz", "AT"),
            "buy a lamp" to SearchPlace("Kurdistan", null),
            "buy a lamp" to SearchPlace("", null)
        ).map { (query, place) ->
            val call = ToolCall(WebSearchTool.NAME, mapOf(WebSearchTool.QUERY to query))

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

        assertEquals(sent.map { it.first }, shown)
    }
}
