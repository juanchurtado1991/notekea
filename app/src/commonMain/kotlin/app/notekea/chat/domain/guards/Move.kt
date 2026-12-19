package app.notekea.chat.domain.guards

import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool

/**
 * What a call does, in the one vocabulary the rules share: what a rule holds back and what it asks for are both a
 * move, so two rules against each other are found by comparing them ([TurnRules]). [tool] is the one tool that makes
 * it, null when several do.
 */
internal enum class Move(val tool: String? = null) {
    READ_NOTE(tool = ReadTool.NAME),
    READ_PAGE(tool = FetchTool.NAME),
    SEARCH_WEB(tool = WebSearchTool.NAME),
    ASK(tool = AskUserTool.NAME),
    ANSWER(tool = AnswerTool.NAME),
    PROPOSE(tool = ProposeTool.NAME),
    CHANGE,
    OTHER_END,
    LOOK;

    companion object {
        /** The moves that end the turn. */
        val ENDS = setOf(ASK, ANSWER, PROPOSE, OTHER_END)

        fun of(call: ToolCall, tool: ChatTool): Move =
            entries.firstOrNull { it.tool == call.name } ?: when (tool.effect) {
                ToolEffect.PROPOSES -> CHANGE
                ToolEffect.ENDS -> OTHER_END
                else -> LOOK
            }
    }
}
