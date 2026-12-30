package app.notekea.feature.chat.domain.turn

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class LastChartTest {
    private val engine = FakeLlmEngine()

    private val runTurn = loopTurn(
        engine,
        NoteTextCache(FakeNoteContentStore()),
        Toolsets(mapOf(WorkKind.WRITE to listOf(ChangeTools.append, ProposeTool())))
    )

    @Test
    fun `a change of the chart the last answer drew is told the chart is drawn again`() = runTest {
        val calls = ArrayDeque(listOf(APPEND, PROPOSE))

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("write")
                asked.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: PROPOSE
                else -> ""
            }
        }

        runTurn(
            TurnTask("agrégale al gráfico un paso para servirlas con queso"),
            VAULT,
            listOf(entry("Recipes/Arepas.md")),
            ActionContext("2026-12-09", lastNotes = listOf("Cómo preparar Arepas.canvas")),
            null
        ).toList()

        val told = engine.generated.joinToString("\n") { prompt ->
            prompt.joinToString { it.text }
        }

        assertEquals(true, "\"Cómo preparar Arepas\" is a chart, not a note" in told)
    }

    private companion object {
        const val APPEND = """{"tool":"append","note":"Cómo preparar Arepas","text":"Servir con queso"}"""
        const val PROPOSE = """{"tool":"propose","summary":"Paso agregado."}"""
    }
}
