package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The figures of an expression are read as the notes they come from write them. */
class ArithmeticFiguresTest {
    private suspend fun calculated(expression: String, read: String): String = resultOf(expression, read).forModel

    private suspend fun resultOf(expression: String, read: String): ToolResult {
        val context = ToolContext(VAULT, emptyList(), TurnTask("was kostet das im Jahr?"), null)
        context.reads.add(RelativePath("Miete.md"), read)

        return CalculateTool().run(ToolCall(CalculateTool.NAME, mapOf(CalculateTool.EXPRESSION to expression)), context)
    }

    // The final review of 2026-12-28: "0,125" was read as 125, and "2 1/2" as 21 over 2.
    @Test
    fun `figures of either style and with a fraction are read whole`() {
        assertEquals(
            listOf(1.0, 2469.0, 10.0, 7.5, null),
            listOf("0,125 * 8", "1.234,50 * 2", "2 1/2 * 4", "1,5 * 5", "1.2.3 * 2").map { Arithmetic.valueOf(it) }
        )
    }

    @Test
    fun `a figure a note read writes is worth what that note says`() = runTest {
        assertEquals(
            listOf(
                "calculate: 1.234 * 12 = 14808",
                "calculate: 1.234 * 12 = 14.8080",
                "calculate: 1.234 * 12 = 14808",
                "calculate: 1.234 * 12 = 14.8080"
            ),
            listOf("Miete 1.234, Strom 38,50", "Mehl 1.234, Salz 0.5", "Miete 1.234", "Miete 900").map {
                calculated("1.234 * 12", it)
            }
        )
    }

    @Test
    fun `a figure of a note that nothing explains says how it was read`() = runTest {
        assertEquals(
            listOf(listOf("1.234 = 1234"), emptyList(), emptyList()),
            listOf("Miete 1.234", "Miete 1.234, Strom 38,50", "Miete 900").map {
                resultOf("1.234 * 12", it).assumed
            }
        )
    }

    // "3.734" that a tool gave, put into the next sum, could be read as 3734.
    @Test
    fun `a result is never written with three decimals that may be thousands`() {
        assertEquals(
            listOf("3.7340", "0.125", "1234.125", "2.5"),
            listOf(3.734, 0.125, 1234.125, 2.5).map { Arithmetic.written(it) }
        )
    }
}
