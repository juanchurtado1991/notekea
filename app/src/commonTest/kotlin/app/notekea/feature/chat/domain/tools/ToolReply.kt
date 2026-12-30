package app.notekea.feature.chat.domain.tools

suspend fun replyOf(
    tool: ChatTool,
    context: ToolContext,
    arguments: Map<String, String>
): String = tool.run(ToolCall(tool.name, arguments), context).forModel

suspend fun replyOf(
    tool: ChatTool,
    context: ToolContext,
    vararg arguments: Pair<String, String>
): String = replyOf(tool, context, arguments.toMap())
