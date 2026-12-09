package app.notekea.chat.domain.loop

import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.tool.change.ChangeTools
import app.notekea.chat.domain.tool.change.ProposeTool
import app.notekea.chat.domain.tool.work.AskUserTool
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
 * The user suite of 2026-12-08: the SWOT of Deep Work drawn, then "which analysis do you want?" asked, and the
 * chart never proposed. A question with a change in the proposal is held back once.
 */
class ProposedQuestionTest {
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(contentStore = FakeNoteContentStore())

    private val runTurn = loopTurn(
        engine = engine,
        cache = cache,
        toolsets = Toolsets(
            byKind = mapOf(
                WorkKind.WRITE to listOf(ChangeTools.makeChart, AskUserTool(), ProposeTool())
            )
        )
    )

    @Test
    fun `a question asked with a chart in the proposal is held back, and the chart proposed`() =
        runTest {
            val calls = ArrayDeque(listOf(CHART, ASK, PROPOSE))

            engine.reply = { messages ->
                val asked = messages.first().text

                when {
                    asked.startsWith(prefix = "You say how a request") -> """{"work":"write","skill":"flowchart"}"""
                    asked.startsWith(prefix = CALLS) -> calls.removeFirstOrNull() ?: PROPOSE
                    else -> ""
                }
            }

            runTurn(
                task = "hazme un análisis FODA de mi nota de Deep Work en un gráfico",
                vaultPath = VAULT,
                notes = listOf(entry(path = "Books/Deep Work.md")),
                context = ActionContext(today = "2026-12-08", notes = listOf("Books/Deep Work")),
                openNote = null
            ).toList()

            val told = engine.generated.joinToString(separator = "\n") { prompt ->
                prompt.joinToString { it.text }
            }

            assertEquals(
                expected = true,
                actual = "Not asked: the proposal already holds a change" in told
            )
        }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val CHART =
            """{"tool":"make_chart","title":"FODA de Deep Work","text":"## Fortalezas\nFocus\n## Debilidades\nMeetings"}"""
        const val ASK =
            """{"tool":"ask_user","question":"¿Qué análisis quieres?","options":["A","B"]}"""
        const val PROPOSE = """{"tool":"propose","summary":"FODA dibujado."}"""
    }
}
