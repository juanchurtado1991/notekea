package app.notekea.chat.domain.tools

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.tools.app.CalculateTool
import app.notekea.chat.domain.tools.reading.ListTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A turn's question to the person: answers to choose from in place of a guess. */
class WorkToolsTest {
    private val context = ToolContext(
        VAULT,
        emptyList(),
        TurnTask("compare the two leases"),
        null
    )

    @Test
    fun `a question to the person ends the turn with its answers, eight at most and each once`() = runTest {
        val ask = AskUserTool()

        val call = ToolCall(
            ask.name,
            mapOf(
                "question" to "Which lease?",
                "options" to "1\n2\n1\n3\n4\n5\n6\nAll of them\n8\n9"
            )
        )

        assertEquals(
            listOf(
                ToolEffect.ENDS,
                listOf("1", "2", "3", "4", "5", "6", "All of them", "8"),
                "asked the person: Which lease? [1 | 2 | 3 | 4 | 5 | 6 | All of them | 8]"
            ),
            listOf(
                ask.effect,
                AskUserTool.optionsOf(call),
                ask.run(call, context).forModel
            )
        )
    }

    @Test
    fun `the new tools write their lines of the prompt and their grammar as any tool does`() {
        val registry = ToolRegistry(
            listOf(
                ListTool(FakeActionRunner()),
                CalculateTool(),
                AskUserTool()
            )
        )

        val schema = registry.schema()

        assertEquals(
            listOf(true, true, true),
            listOf(
                "- list:" in registry.described() || "list" in registry.described(),
                "\"calculate\"" in schema,
                "\"options\"" in schema
            )
        )
    }
}
