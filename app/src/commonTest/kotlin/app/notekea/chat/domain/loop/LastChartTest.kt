package app.notekea.chat.domain.loop

import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.tool.change.ChangeTools
import app.notekea.chat.domain.tool.change.ProposeTool
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The user suite on main, 2026-12-09: a chart is a file of the vault, never among the notes the chat is given, so
 * "add a step to the chart" was still told no note has its name. The last answer's charts are the turn's to name.
 */
class LastChartTest {
    private val engine = FakeLlmEngine()

    private val runTurn = loopTurn(
        engine = engine,
        cache = NoteTextCache(contentStore = FakeNoteContentStore()),
        toolsets = Toolsets(
            byKind = mapOf(WorkKind.WRITE to listOf(ChangeTools.append, ProposeTool()))
        )
    )

    @Test
    fun `a change of the chart the last answer drew is told the chart is drawn again`() = runTest {
        val calls = ArrayDeque(listOf(APPEND, PROPOSE))

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"write","skill":"none"}"""
                asked.startsWith(prefix = CALLS) -> calls.removeFirstOrNull() ?: PROPOSE
                else -> ""
            }
        }

        runTurn(
            task = "agrégale al gráfico un paso para servirlas con queso",
            vaultPath = VAULT,
            notes = listOf(entry(path = "Recipes/Arepas.md")),
            context = ActionContext(
                today = "2026-12-09",
                lastNotes = listOf("Cómo preparar Arepas.canvas")
            ),
            openNote = null
        ).toList()

        val told = engine.generated.joinToString(separator = "\n") { prompt ->
            prompt.joinToString { it.text }
        }

        assertEquals(
            expected = true,
            actual = "\"Cómo preparar Arepas\" is a chart, not a note" in told
        )
    }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val APPEND =
            """{"tool":"append","note":"Cómo preparar Arepas","text":"Servir con queso"}"""
        const val PROPOSE = """{"tool":"propose","summary":"Paso agregado."}"""
    }
}
