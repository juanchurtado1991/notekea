package app.notekea.chat.domain.turn

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.tools.app.CalculateTool
import app.notekea.chat.domain.tools.lookup.ReadTool

/** [texts] as entries of what a turn found, of [origin]: a tool's results unless said. */
internal fun foundOf(vararg texts: String, origin: FoundOrigin = FoundOrigin.RESULT): List<Found> =
    texts.map { Found(it, origin) }

/** The note [name] as read, its text [body]. */
internal fun foundRead(name: String, body: String): Found = Found(
    ToolResult("read \"$name\":\n$body", notes = listOf(name)),
    FoundOrigin.RESULT,
    ToolCall(ReadTool.NAME, mapOf(ReadTool.NOTE to name))
)

/** The figure [worked] a call of [tool] worked out. */
internal fun foundWorked(worked: String, tool: String = CalculateTool.NAME): Found = Found(
    ToolResult(worked, worked = worked),
    FoundOrigin.RESULT,
    ToolCall(tool)
)
