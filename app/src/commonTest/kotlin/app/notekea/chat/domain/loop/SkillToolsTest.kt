package app.notekea.chat.domain.loop

import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.tool.change.ChangeTools
import app.notekea.chat.domain.tool.change.ProposeTool
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Dogfood of 2026-12-07: after make_cards made twice the E4B drew a chart nobody asked for, and after make_chart it
 * made cards ("crea tarjetas de estudio sobre ghost", bubble sort's chart, the arepas' chart). Cards and charts are
 * given to the turn whose skill makes them alone.
 */
class SkillToolsTest {
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(contentStore = FakeNoteContentStore())

    private val toolsets = Toolsets(
        byKind = mapOf(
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
        val offered =
            listOf("study cards", "flowchart", "grouped chart", "none").associateWith { skill ->
                listOf(ChangeTools.makeCards.name, ChangeTools.makeChart.name).filter {
                    it in promptOf(skill = skill)
                }
            }

        assertEquals(
            expected = mapOf(
                "study cards" to listOf(ChangeTools.makeCards.name),
                "flowchart" to listOf(ChangeTools.makeChart.name),
                "grouped chart" to listOf(ChangeTools.makeChart.name),
                "none" to emptyList()
            ),
            actual = offered
        )
    }

    private suspend fun promptOf(skill: String): String {
        engine.generated.clear()

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"write","skill":"$skill"}"""
                asked.startsWith(prefix = CALLS) -> """{"tool":"propose"}"""
                else -> "no"
            }
        }

        loopTurn(engine = engine, cache = cache, toolsets = toolsets)(
            task = "crea tarjetas de estudio sobre ghost",
            vaultPath = VAULT,
            notes = emptyList(),
            context = ActionContext(today = "2026-12-07"),
            openNote = null
        ).toList()

        return engine.generated.first { it.first().text.startsWith(prefix = CALLS) }.first().text
    }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
    }
}
