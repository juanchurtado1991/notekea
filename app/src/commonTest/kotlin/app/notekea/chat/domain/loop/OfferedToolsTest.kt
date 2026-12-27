package app.notekea.chat.domain.loop

import app.notekea.chat.domain.guards.RulesOfApp
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.Found
import app.notekea.chat.domain.turn.FoundOrigin
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.WorkKind
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The ends a turn is offered: those that fit what it has done, so a wrong one need not be held back. */
class OfferedToolsTest {
    private val ends = listOf(AskUserTool.NAME, ProposeTool.NAME, AnswerTool.NAME)

    private fun stateOf(task: String, kind: WorkKind, isWeb: Boolean = false): TurnState = RulesOfApp.stateOf(
        task,
        loopToolsets().of(kind, TurnTask(task), isWeb).tools,
        isWeb = isWeb,
        kind = kind
    )

    private fun endsOf(state: TurnState, isEnding: Boolean = false): List<String> = OfferedTools
        .of(state, isEnding)
        .tools
        .map { it.name }
        .filter { it in ends }

    @Test
    fun `a turn with no change added may answer and not propose, one with a change propose and not answer`() = runTest {
        val offered = listOf(WorkKind.WRITE, WorkKind.ORGANIZE).map { kind ->
            val state = stateOf("write a note called Figs", kind)
            val before = endsOf(state)
            val call = ToolCall(ChangeTools.createNote.name, mapOf("title" to "Figs"))
            ChangeTools.createNote.run(call, state.turn)
            before to endsOf(state)
        }

        val answered = listOf(AskUserTool.NAME, AnswerTool.NAME)
        val proposed = listOf(AskUserTool.NAME, ProposeTool.NAME)

        assertEquals(
            listOf(answered to proposed, answered to proposed),
            offered
        )
    }

    // Research ended with no search: "Compost needs greens and browns", from nothing.
    @Test
    fun `a turn asked for the web is offered no end but a question until it searches, or must end`() {
        val offered = listOf(WorkKind.ASK, WorkKind.WRITE).map { kind ->
            val state = stateOf("research how to make compost at home", kind, isWeb = true)
            val before = endsOf(state)
            val ending = endsOf(state, isEnding = true)
            state.found += Found(ToolResult("Greens."), FoundOrigin.RESULT, ToolCall(WebSearchTool.NAME))
            listOf(before, ending, endsOf(state))
        }

        val asked = listOf(AskUserTool.NAME)
        val answered = asked + AnswerTool.NAME

        assertEquals(
            List(2) { listOf(asked, answered, answered) },
            offered
        )
    }
}
