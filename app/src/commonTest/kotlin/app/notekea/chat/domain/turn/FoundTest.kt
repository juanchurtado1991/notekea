package app.notekea.chat.domain.turn

import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.context.FittedContext
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.lookup.SearchTool
import kotlin.test.Test
import kotlin.test.assertEquals

/** What an entry is comes from the tool and the loop that made it, never from how its text reads. */
class FoundTest {
    @Test
    fun `an entry is of the tool that gave it, and only when it is a result`() {
        val read = foundRead("Lease", "search \"rent\": nothing found.")
        val again = Found("(read Lease again)", FoundOrigin.MADE_AGAIN, read.call)

        assertEquals(
            listOf(true, false, false),
            listOf(read.isOf(ReadTool.NAME), read.isOf(SearchTool.NAME), again.isOf(ReadTool.NAME))
        )
    }

    @Test
    fun `a fit is typed by the lines before what it kept, and a cut entry keeps what its tool knew`() {
        val found = listOf("A" to "1", "B" to "2", "C" to "3").map { (name, body) -> foundRead(name, body) }

        val fitted = FittedContext(
            listOf(
                "(dropped)",
                ContextBudget.RECALLED + "A",
                found[1].text,
                "read \"C" + ContextBudget.CUT
            ),
            1
        )

        val typed = Found.fittedOf(fitted = fitted, entries = found)

        assertEquals(
            listOf(FoundOrigin.DROPPED, FoundOrigin.KEPT_ASIDE, FoundOrigin.RESULT, FoundOrigin.RESULT),
            typed.map { it.origin }
        )

        assertEquals(
            listOf(fitted.entries, listOf("C")),
            listOf(Found.textsOf(typed), typed.last().result.notes)
        )
    }

    @Test
    fun `what was kept aside is empty only when every result dropped was`() {
        val empty = Found(ToolResult("search \"rent\": nothing found.", true), FoundOrigin.RESULT)
        val full = foundRead("Lease", "950")

        val asides = listOf(listOf(empty, full), listOf(empty, empty)).map { dropped ->
            val fitted = FittedContext(listOf("(dropped)", "kept", "newest"), dropped.size)
            Found.fittedOf(fitted, dropped + full)[1].result.isEmpty
        }

        assertEquals(listOf(false, true), asides)
    }
}
