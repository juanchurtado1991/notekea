package app.notekea.feature.chat.domain.turn

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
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

class SkillToolsTest {
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(FakeNoteContentStore())

    private val toolsets = Toolsets(
        mapOf(
            WorkKind.WRITE to listOf(
                ChangeTools.writeNote,
                ChangeTools.makeCards,
                ChangeTools.makeChart,
                ProposeTool()
            )
        )
    )

    @Test
    fun `cards and charts are offered only to the skill that makes them`() = runTest {
        val offered = listOf("study cards", "flowchart", "grouped chart", "none").associateWith { skill ->
            listOf(ChangeTools.makeCards.name, ChangeTools.makeChart.name).filter {
                it in promptOf(skill)
            }
        }

        assertEquals(
            mapOf(
                "study cards" to listOf(ChangeTools.makeCards.name),
                "flowchart" to listOf(ChangeTools.makeChart.name),
                "grouped chart" to listOf(ChangeTools.makeChart.name),
                "none" to emptyList()
            ),
            offered
        )
    }

    private suspend fun promptOf(skill: String): String {
        engine.generated.clear()

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("write", skill)
                asked.startsWith(LOOP_PROMPT) -> """{"tool":"propose"}"""
                else -> "no"
            }
        }

        loopTurn(engine = engine, cache = cache, toolsets = toolsets)(
            TurnTask("crea tarjetas de estudio sobre ghost"),
            VAULT,
            emptyList(),
            ActionContext("2026-12-07"),
            null
        ).toList()

        return engine.generated
            .first { it.isLoopCall() }
            .first()
            .text
    }
}
