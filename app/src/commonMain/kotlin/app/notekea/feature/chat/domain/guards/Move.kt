package app.notekea.feature.chat.domain.guards

import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolEffect
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.tools.web.WebSearchTool
import app.notekea.feature.chat.domain.tools.work.AnswerTool

internal enum class Move(val tool: String? = null) {
    SEARCH_WEB(WebSearchTool.NAME),
    ANSWER(AnswerTool.NAME),
    PROPOSE(ProposeTool.NAME),
    CHANGE,
    OTHER_END,
    LOOK;

    companion object {
        fun of(call: ToolCall, tool: ChatTool): Move =
            entries.firstOrNull { it.tool == call.name } ?: when (tool.effect) {
                ToolEffect.PROPOSES -> CHANGE
                ToolEffect.ENDS -> OTHER_END
                else -> LOOK
            }
    }
}
