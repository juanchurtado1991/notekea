package app.notekea.feature.chat.domain.turn

import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolResult
import app.notekea.feature.chat.domain.tools.app.CalculateTool
import app.notekea.feature.chat.domain.tools.lookup.ReadTool

internal fun foundOf(vararg texts: String, origin: FoundOrigin = FoundOrigin.RESULT): List<Found> =
    texts.map { Found(it, origin) }

internal fun foundRead(name: String, body: String): Found = Found(
    ToolResult("read \"$name\":\n$body", notes = listOf(name)),
    FoundOrigin.RESULT,
    ToolCall(ReadTool.NAME, mapOf(ReadTool.NOTE to name))
)

internal fun foundWorked(worked: String, tool: String = CalculateTool.NAME): Found = Found(
    ToolResult(worked, worked = worked),
    FoundOrigin.RESULT,
    ToolCall(tool)
)
